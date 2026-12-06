package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.sincronizacao.DestinoTelemetriaSincronizacao.RegistroTelemetria;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.OrdemServicoRepositorio;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Consumidor do canal Redis reverso {@value CanaisRedis#CANAL_OS_ODM_PARA_ORM}.
 * Valida o bloqueio anti-loop SHA-256, localiza o {@code idSql} correspondente em
 * {@link MapeamentoId}, aplica a decisao do cliente diretamente no SQLite via
 * {@link OrdemServicoRepositorio#aplicarDecisaoCliente(Long, boolean, String)} (sem gravar
 * novo {@code EventoOutbox}) e reporta a latencia medida em {@code /api/v1/sincronizacoes}.
 */
public class SincronizadorOsOdmParaOrm {

    /** Nome logico da entidade sincronizada por este componente. */
    public static final String ENTIDADE_ORDEM_SERVICO = MonitorOutboxService.ENTIDADE_ORDEM_SERVICO;

    /** Direcao registrada na telemetria para eventos vindos do MongoDB para o SQLite. */
    public static final String DIRECAO_ODM_PARA_ORM = "ODM_PARA_ORM";

    private final OrdemServicoRepositorio ordemRepositorio;
    private final MapeamentoIdRepositorio mapeamentoRepositorio;
    private final AntiLoopHashService antiLoopService;
    private final DestinoTelemetriaSincronizacao destinoTelemetria;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o sincronizador reverso ODM para ORM com telemetria opcional.
     *
     * @param ordemRepositorio      repositorio SQLite de ordens de servico
     * @param mapeamentoRepositorio repositorio SQLite da tabela {@code mapeamento_ids}
     * @param antiLoopService       servico de hash SHA-256 e prevencao de eco
     * @param destinoTelemetria     destino HTTP para postagem de latencia em {@code /api/v1/sincronizacoes}
     */
    public SincronizadorOsOdmParaOrm(
            OrdemServicoRepositorio ordemRepositorio,
            MapeamentoIdRepositorio mapeamentoRepositorio,
            AntiLoopHashService antiLoopService,
            DestinoTelemetriaSincronizacao destinoTelemetria) {
        this.ordemRepositorio = ordemRepositorio;
        this.mapeamentoRepositorio = mapeamentoRepositorio;
        this.antiLoopService = antiLoopService;
        this.destinoTelemetria = destinoTelemetria;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Processa uma mensagem JSON publicada pela {@code os-api} no canal
     * {@value CanaisRedis#CANAL_OS_ODM_PARA_ORM}, atualiza o SQLite local e posta a latencia.
     *
     * @param mensagemJson envelope JSON de {@link EventoCrud} com a decisao do cliente
     * @return {@code true} quando a decisao foi aplicada no SQLite; {@code false} se ignorada ou bloqueada
     */
    public boolean processarMensagemRecebida(String mensagemJson) {
        long inicioNanos = System.nanoTime();
        EventoCrud evento = EventoCrud.deJson(mensagemJson);

        if (!ENTIDADE_ORDEM_SERVICO.equalsIgnoreCase(evento.getEntidade())) {
            return false;
        }
        if (!EventoCrud.ORIGEM_API.equals(evento.getOrigem())) {
            return false;
        }

        JsonNode payload = lerPayloadJson(evento.getPayloadJson());
        String hash = (evento.getHashConteudo() != null && !evento.getHashConteudo().isBlank())
                ? evento.getHashConteudo()
                : antiLoopService.calcularHashSha256(evento.getPayloadJson());

        Optional<MapeamentoId> mapeamento = localizarMapeamento(evento);

        if (antiLoopService.deveBloquearEvento(evento, EventoCrud.ORIGEM_DESKTOP, mapeamento, hash)) {
            reportarTelemetria(
                    mapeamento.map(MapeamentoId::getIdSql).orElse(evento.getIdSql()),
                    evento.getIdMongo(),
                    evento.getOperacao(),
                    "BLOQUEADO_ANTILOOP",
                    hash,
                    calcularLatenciaMs(evento.getOcorridoEm(), inicioNanos),
                    "Evento bloqueado pela verificacao anti-loop SHA-256.");
            return false;
        }

        Integer idSql = resolverIdSql(evento, mapeamento, payload);
        if (idSql == null) {
            reportarTelemetria(
                    null,
                    evento.getIdMongo(),
                    evento.getOperacao(),
                    "ERRO",
                    hash,
                    calcularLatenciaMs(evento.getOcorridoEm(), inicioNanos),
                    "MapeamentoId nao encontrado para correlacionar idMongo=" + evento.getIdMongo());
            return false;
        }

        if (!payload.has("aprovado") || payload.get("aprovado").isNull()) {
            reportarTelemetria(
                    idSql,
                    evento.getIdMongo(),
                    evento.getOperacao(),
                    "ERRO",
                    hash,
                    calcularLatenciaMs(evento.getOcorridoEm(), inicioNanos),
                    "Payload reverso sem campo obrigatorio 'aprovado'.");
            return false;
        }

        boolean aprovado = payload.get("aprovado").asBoolean();
        String comentario = payload.path("comentario").asText("");

        try {
            OrdemServico atualizada = ordemRepositorio.aplicarDecisaoCliente(
                    idSql.longValue(), aprovado, comentario);

            mapeamentoRepositorio.registrarOuAtualizar(
                    ENTIDADE_ORDEM_SERVICO, idSql, evento.getIdMongo(), hash);
            antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_DESKTOP, hash);

            long latenciaMs = calcularLatenciaMs(evento.getOcorridoEm(), inicioNanos);
            String detalhe = (aprovado ? "Aprovacao" : "Solicitacao de revisao")
                    + " aplicada no SQLite (protocolo " + atualizada.getProtocolo()
                    + ", status=" + atualizada.getStatus().name() + ").";
            reportarTelemetria(
                    idSql,
                    evento.getIdMongo(),
                    evento.getOperacao() != null ? evento.getOperacao() : "ATUALIZACAO",
                    "SUCESSO",
                    hash,
                    latenciaMs,
                    detalhe);
            return true;
        } catch (RuntimeException e) {
            reportarTelemetria(
                    idSql,
                    evento.getIdMongo(),
                    evento.getOperacao() != null ? evento.getOperacao() : "ATUALIZACAO",
                    "ERRO",
                    hash,
                    calcularLatenciaMs(evento.getOcorridoEm(), inicioNanos),
                    "Falha ao aplicar decisao no SQLite: " + e.getMessage());
            throw e;
        }
    }

    private Optional<MapeamentoId> localizarMapeamento(EventoCrud evento) {
        if (evento.getIdMongo() != null && !evento.getIdMongo().isBlank()) {
            Optional<MapeamentoId> porMongo = mapeamentoRepositorio.buscarPorEntidadeEIdMongo(
                    ENTIDADE_ORDEM_SERVICO, evento.getIdMongo());
            if (porMongo.isPresent()) {
                return porMongo;
            }
        }
        if (evento.getIdSql() != null) {
            return mapeamentoRepositorio.buscarPorEntidadeEIdSql(ENTIDADE_ORDEM_SERVICO, evento.getIdSql());
        }
        return Optional.empty();
    }

    private Integer resolverIdSql(EventoCrud evento, Optional<MapeamentoId> mapeamento, JsonNode payload) {
        if (mapeamento.isPresent() && mapeamento.get().getIdSql() != null) {
            return mapeamento.get().getIdSql();
        }
        if (evento.getIdSql() != null) {
            return evento.getIdSql();
        }
        if (payload.hasNonNull("idSql") && payload.get("idSql").isInt()) {
            return payload.get("idSql").asInt();
        }
        String protocolo = payload.path("protocolo").asText("");
        if (!protocolo.isBlank()) {
            return ordemRepositorio.buscarPorProtocolo(protocolo)
                    .map(OrdemServico::getId)
                    .orElse(null);
        }
        return null;
    }

    private JsonNode lerPayloadJson(String payloadJson) {
        if (payloadJson == null || payloadJson.isBlank()) {
            return objectMapper.createObjectNode();
        }
        try {
            return objectMapper.readTree(payloadJson);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Payload JSON invalido no evento reverso ODM para ORM", e);
        }
    }

    private long calcularLatenciaMs(String ocorridoEmIso, long inicioNanos) {
        long processamentoMs = Math.max(1L, Duration.ofNanos(System.nanoTime() - inicioNanos).toMillis());
        if (ocorridoEmIso != null && !ocorridoEmIso.isBlank()) {
            try {
                long fimAFimMs = Duration.between(Instant.parse(ocorridoEmIso), Instant.now()).toMillis();
                if (fimAFimMs >= 0 && fimAFimMs < 86_400_000L) {
                    return Math.max(fimAFimMs, processamentoMs);
                }
            } catch (RuntimeException ignored) {
                // Usa tempo de processamento local caso o carimbo nao seja ISO-8601 valido
            }
        }
        return processamentoMs;
    }

    private void reportarTelemetria(
            Integer idSql,
            String idMongo,
            String operacao,
            String status,
            String hash,
            long latenciaMs,
            String detalhes) {
        if (destinoTelemetria == null) {
            return;
        }
        destinoTelemetria.registrar(new RegistroTelemetria(
                ENTIDADE_ORDEM_SERVICO,
                DIRECAO_ODM_PARA_ORM,
                idSql,
                idMongo,
                operacao != null ? operacao : "ATUALIZACAO",
                status,
                hash,
                latenciaMs,
                CanaisRedis.CANAL_OS_ODM_PARA_ORM,
                detalhes));
    }
}
