package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.CatalogoCanonico;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.redis.PublicadorEventos;
import br.ufg.inf.ordemsync.orm.CatalogoItem;
import br.ufg.inf.ordemsync.orm.CatalogoItemRepositorio;
import br.ufg.inf.ordemsync.orm.EventoOutbox;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.TipoCatalogoItem;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Orquestra a sincronizacao bidirecional da entidade {@link CatalogoItem} utilizando o canal Redis
 * {@value CanaisRedis#CANAL_CATALOGO}, a tabela {@code EventoOutbox}, a tabela {@code MapeamentoId}
 * e o bloqueio anti-loop SHA-256 ({@link AntiLoopHashService}).
 */
public class SincronizadorCatalogo {

    /** Nome logico da entidade sincronizada por este componente. */
    public static final String ENTIDADE_CATALOGO = "CATALOGO_ITEM";

    private final CatalogoItemRepositorio catalogoRepositorio;
    private final OutboxRepositorio outboxRepositorio;
    private final MapeamentoIdRepositorio mapeamentoRepositorio;
    private final PublicadorEventos publicador;
    private final DestinoApiCatalogo destinoApi;
    private final AntiLoopHashService antiLoopService;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o sincronizador de catalogo com todos os colaboradores necessarios.
     *
     * @param catalogoRepositorio   repositorio SQLite de itens do catalogo
     * @param outboxRepositorio     repositorio SQLite da fila de outbox
     * @param mapeamentoRepositorio repositorio SQLite de correlacao de IDs
     * @param publicador            publicador de mensagens no canal Redis
     * @param destinoApi            cliente HTTP para gravacao na {@code os-api}
     * @param antiLoopService       servico de hash SHA-256 e bloqueio anti-loop
     */
    public SincronizadorCatalogo(
            CatalogoItemRepositorio catalogoRepositorio,
            OutboxRepositorio outboxRepositorio,
            MapeamentoIdRepositorio mapeamentoRepositorio,
            PublicadorEventos publicador,
            DestinoApiCatalogo destinoApi,
            AntiLoopHashService antiLoopService) {
        this.catalogoRepositorio = catalogoRepositorio;
        this.outboxRepositorio = outboxRepositorio;
        this.mapeamentoRepositorio = mapeamentoRepositorio;
        this.publicador = publicador;
        this.destinoApi = destinoApi;
        this.antiLoopService = antiLoopService;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Le os eventos pendentes da entidade {@value #ENTIDADE_CATALOGO} em {@code eventos_outbox}
     * e publica no canal {@value CanaisRedis#CANAL_CATALOGO}.
     *
     * @return quantidade de eventos publicados com sucesso
     */
    public int processarOutboxPendentes() {
        List<EventoOutbox> pendentes = outboxRepositorio.listarPendentes();
        int publicados = 0;

        for (EventoOutbox eventoOutbox : pendentes) {
            if (!ENTIDADE_CATALOGO.equalsIgnoreCase(eventoOutbox.getEntidade())) {
                continue;
            }
            try {
                CatalogoItem itemSql = objectMapper.readValue(eventoOutbox.getPayloadJson(), CatalogoItem.class);
                Optional<MapeamentoId> mapeamento = mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                        ENTIDADE_CATALOGO, eventoOutbox.getIdEntidade());
                String idMongo = mapeamento.map(MapeamentoId::getIdMongo).orElse(null);

                CatalogoCanonico canonico = CatalogoCanonico.deCatalogoSql(itemSql, idMongo);
                canonico.setIdSql(eventoOutbox.getIdEntidade());
                String hash = canonico.calcularHashSha256();

                EventoCrud eventoCrud = EventoCrud.criar(
                        EventoCrud.ORIGEM_DESKTOP,
                        ENTIDADE_CATALOGO,
                        eventoOutbox.getOperacao().name(),
                        eventoOutbox.getIdEntidade(),
                        idMongo,
                        hash,
                        canonico.paraJson());

                publicador.publicar(CanaisRedis.CANAL_CATALOGO, eventoCrud.paraJson());
                outboxRepositorio.marcarComoEnviado(eventoOutbox.getId());
                publicados++;
            } catch (Exception e) {
                outboxRepositorio.registrarFalhaEnvio(eventoOutbox.getId());
            }
        }
        return publicados;
    }

    /**
     * Processa uma mensagem JSON recebida do canal {@value CanaisRedis#CANAL_CATALOGO},
     * aplicando o bloqueio anti-loop SHA-256 antes de gravar no destino correspondente.
     *
     * @param mensagemJson conteudo JSON de um {@link EventoCrud}
     * @return {@code true} se a alteracao foi sincronizada, {@code false} se bloqueada ou ignorada
     */
    public boolean processarMensagemRecebida(String mensagemJson) {
        EventoCrud evento = EventoCrud.deJson(mensagemJson);
        if (!ENTIDADE_CATALOGO.equalsIgnoreCase(evento.getEntidade())) {
            return false;
        }

        CatalogoCanonico canonico = CatalogoCanonico.deJson(evento.getPayloadJson());
        String hash = (evento.getHashConteudo() != null && !evento.getHashConteudo().isBlank())
                ? evento.getHashConteudo()
                : canonico.calcularHashSha256();

        if (EventoCrud.ORIGEM_DESKTOP.equals(evento.getOrigem())) {
            return sincronizarParaApi(evento, canonico, hash);
        }
        if (EventoCrud.ORIGEM_API.equals(evento.getOrigem())) {
            return sincronizarParaSqlite(evento, canonico, hash);
        }
        return false;
    }

    private boolean sincronizarParaApi(EventoCrud evento, CatalogoCanonico canonico, String hash) {
        if (destinoApi == null) {
            return false;
        }
        Optional<MapeamentoId> existente = mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                ENTIDADE_CATALOGO, evento.getIdSql());

        if (antiLoopService.deveBloquearEvento(evento, EventoCrud.ORIGEM_API, existente, hash)) {
            return false;
        }

        if (OperacaoOutbox.EXCLUSAO.name().equalsIgnoreCase(evento.getOperacao())) {
            String idMongo = existente.map(MapeamentoId::getIdMongo)
                    .orElseGet(() -> resolverIdMongoRemoto(evento, canonico));
            if (idMongo != null && !idMongo.isBlank()) {
                destinoApi.remover(idMongo);
                mapeamentoRepositorio.registrarOuAtualizar(
                        ENTIDADE_CATALOGO, evento.getIdSql(), idMongo, "EXCLUIDO:" + hash);
                antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_API, hash);
                return true;
            }
            return false;
        }

        String idMongoAtual = existente.map(MapeamentoId::getIdMongo)
                .orElseGet(() -> resolverIdMongoRemoto(evento, canonico));
        String idMongoConfirmado;
        if (idMongoAtual == null || idMongoAtual.isBlank()) {
            idMongoConfirmado = destinoApi.criar(canonico);
        } else {
            idMongoConfirmado = destinoApi.atualizar(idMongoAtual, canonico);
        }

        mapeamentoRepositorio.registrarOuAtualizar(
                ENTIDADE_CATALOGO, evento.getIdSql(), idMongoConfirmado, hash);
        antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_API, hash);
        return true;
    }

    private boolean sincronizarParaSqlite(EventoCrud evento, CatalogoCanonico canonico, String hash) {
        Optional<MapeamentoId> mapeamento = mapeamentoRepositorio.buscarPorEntidadeEIdMongo(
                ENTIDADE_CATALOGO, evento.getIdMongo());

        if (antiLoopService.deveBloquearEvento(evento, EventoCrud.ORIGEM_DESKTOP, mapeamento, hash)) {
            return false;
        }

        if (OperacaoOutbox.EXCLUSAO.name().equalsIgnoreCase(evento.getOperacao())) {
            Integer idSql = mapeamento.map(MapeamentoId::getIdSql).orElse(evento.getIdSql());
            if (idSql != null) {
                catalogoRepositorio.removerPorId(idSql);
                mapeamentoRepositorio.registrarOuAtualizar(
                        ENTIDADE_CATALOGO, idSql, evento.getIdMongo(), "EXCLUIDO:" + hash);
                antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_DESKTOP, hash);
                return true;
            }
            return false;
        }

        Optional<CatalogoItem> existenteSql = mapeamento
                .map(MapeamentoId::getIdSql)
                .flatMap(catalogoRepositorio::buscarPorId)
                .or(() -> catalogoRepositorio.buscarPorCodigo(canonico.getCodigo()));

        CatalogoItem persistido;
        if (existenteSql.isPresent()) {
            CatalogoItem atual = existenteSql.get();
            atual.setCodigo(canonico.getCodigo());
            atual.setNome(canonico.getNome());
            atual.setTipo(converterTipo(canonico.getTipo()));
            atual.setUnidadeMedida(canonico.getUnidadeMedida());
            atual.setValorUnitarioPadrao(canonico.getValorUnitarioPadrao());
            atual.setEstoqueAtual(canonico.getEstoqueAtual());
            persistido = catalogoRepositorio.atualizar(atual);
        } else {
            CatalogoItem novo = canonico.paraCatalogoSql();
            novo.setId(null);
            persistido = catalogoRepositorio.criar(novo);
        }

        mapeamentoRepositorio.registrarOuAtualizar(
                ENTIDADE_CATALOGO, persistido.getId(), evento.getIdMongo(), hash);
        antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_DESKTOP, hash);
        return true;
    }

    private String resolverIdMongoRemoto(EventoCrud evento, CatalogoCanonico canonico) {
        if (evento.getIdMongo() != null && !evento.getIdMongo().isBlank()) {
            return evento.getIdMongo();
        }
        if (canonico.getCodigo() != null && !canonico.getCodigo().isBlank()) {
            return destinoApi.buscarIdPorCodigo(canonico.getCodigo()).orElse(null);
        }
        return null;
    }

    private TipoCatalogoItem converterTipo(String tipo) {
        try {
            return tipo != null && !tipo.isBlank()
                    ? TipoCatalogoItem.valueOf(tipo.trim().toUpperCase(Locale.ROOT))
                    : TipoCatalogoItem.PECA;
        } catch (IllegalArgumentException e) {
            return TipoCatalogoItem.PECA;
        }
    }
}
