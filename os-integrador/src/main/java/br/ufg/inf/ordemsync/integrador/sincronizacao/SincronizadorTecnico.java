package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.TecnicoCanonico;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.redis.PublicadorEventos;
import br.ufg.inf.ordemsync.orm.EventoOutbox;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.Tecnico;
import br.ufg.inf.ordemsync.orm.TecnicoRepositorio;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

/**
 * Orquestra a sincronizacao bidirecional da entidade Tecnico utilizando o canal Redis
 * {@code ordemsync:tecnicos}, a tabela {@code EventoOutbox}, a tabela {@code MapeamentoId}
 * e o servico {@link AntiLoopHashService}.
 */
public class SincronizadorTecnico {

    /** Nome logico da entidade sincronizada por este componente. */
    public static final String ENTIDADE_TECNICO = "TECNICO";

    private final TecnicoRepositorio tecnicoRepositorio;
    private final OutboxRepositorio outboxRepositorio;
    private final MapeamentoIdRepositorio mapeamentoRepositorio;
    private final PublicadorEventos publicador;
    private final DestinoApiTecnico destinoApi;
    private final AntiLoopHashService antiLoopService;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o sincronizador de tecnicos com todos os colaboradores necessarios.
     *
     * @param tecnicoRepositorio    repositorio SQLite de tecnicos
     * @param outboxRepositorio     repositorio SQLite de eventos outbox
     * @param mapeamentoRepositorio repositorio SQLite de correlacao de IDs
     * @param publicador            publicador de mensagens no canal Redis
     * @param destinoApi            cliente HTTP para gravacao na {@code os-api}
     * @param antiLoopService       servico de hash SHA-256 e bloqueio anti-loop
     */
    public SincronizadorTecnico(
            TecnicoRepositorio tecnicoRepositorio,
            OutboxRepositorio outboxRepositorio,
            MapeamentoIdRepositorio mapeamentoRepositorio,
            PublicadorEventos publicador,
            DestinoApiTecnico destinoApi,
            AntiLoopHashService antiLoopService) {
        this.tecnicoRepositorio = tecnicoRepositorio;
        this.outboxRepositorio = outboxRepositorio;
        this.mapeamentoRepositorio = mapeamentoRepositorio;
        this.publicador = publicador;
        this.destinoApi = destinoApi;
        this.antiLoopService = antiLoopService;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Le os eventos pendentes da entidade {@value #ENTIDADE_TECNICO} em {@code eventos_outbox}
     * e publica no canal {@value CanaisRedis#CANAL_TECNICOS}.
     *
     * @return quantidade de eventos publicados com sucesso
     */
    public int processarOutboxPendentes() {
        List<EventoOutbox> pendentes = outboxRepositorio.listarPendentes();
        int publicados = 0;

        for (EventoOutbox eventoOutbox : pendentes) {
            if (!ENTIDADE_TECNICO.equalsIgnoreCase(eventoOutbox.getEntidade())) {
                continue;
            }
            try {
                Tecnico tecnicoSql = objectMapper.readValue(eventoOutbox.getPayloadJson(), Tecnico.class);
                Optional<MapeamentoId> mapeamento = mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                        ENTIDADE_TECNICO, eventoOutbox.getIdEntidade());
                String idMongo = mapeamento.map(MapeamentoId::getIdMongo).orElse(null);

                TecnicoCanonico canonico = TecnicoCanonico.deTecnicoSql(tecnicoSql, idMongo);
                canonico.setIdSql(eventoOutbox.getIdEntidade());
                String hash = canonico.calcularHashSha256();

                EventoCrud eventoCrud = EventoCrud.criar(
                        EventoCrud.ORIGEM_DESKTOP,
                        ENTIDADE_TECNICO,
                        eventoOutbox.getOperacao().name(),
                        eventoOutbox.getIdEntidade(),
                        idMongo,
                        hash,
                        canonico.paraJson());

                publicador.publicar(CanaisRedis.CANAL_TECNICOS, eventoCrud.paraJson());
                outboxRepositorio.marcarComoEnviado(eventoOutbox.getId());
                publicados++;
            } catch (Exception e) {
                outboxRepositorio.registrarFalhaEnvio(eventoOutbox.getId());
            }
        }
        return publicados;
    }

    /**
     * Processa uma mensagem JSON recebida do canal {@value CanaisRedis#CANAL_TECNICOS},
     * aplicando o bloqueio anti-loop SHA-256 antes de gravar no destino.
     *
     * @param mensagemJson conteudo JSON de um {@link EventoCrud}
     * @return {@code true} se a mensagem produziu alteracao sincronizada, {@code false} se bloqueada ou ignorada
     */
    public boolean processarMensagemRecebida(String mensagemJson) {
        EventoCrud evento = EventoCrud.deJson(mensagemJson);
        if (!ENTIDADE_TECNICO.equalsIgnoreCase(evento.getEntidade())) {
            return false;
        }

        TecnicoCanonico canonico = TecnicoCanonico.deJson(evento.getPayloadJson());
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

    private boolean sincronizarParaApi(EventoCrud evento, TecnicoCanonico canonico, String hash) {
        if (destinoApi == null) {
            return false;
        }
        Optional<MapeamentoId> existente = mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                ENTIDADE_TECNICO, evento.getIdSql());

        if (antiLoopService.deveBloquearEvento(evento, EventoCrud.ORIGEM_API, existente, hash)) {
            return false;
        }

        if (OperacaoOutbox.EXCLUSAO.name().equalsIgnoreCase(evento.getOperacao())) {
            String idMongo = existente.map(MapeamentoId::getIdMongo).orElse(evento.getIdMongo());
            if (idMongo != null && !idMongo.isBlank()) {
                destinoApi.remover(idMongo);
                mapeamentoRepositorio.registrarOuAtualizar(
                        ENTIDADE_TECNICO, evento.getIdSql(), idMongo, "EXCLUIDO:" + hash);
                antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_API, hash);
                return true;
            }
            return false;
        }

        String idMongoAtual = existente.map(MapeamentoId::getIdMongo).orElse(evento.getIdMongo());
        String idMongoConfirmado;
        if (idMongoAtual == null || idMongoAtual.isBlank()) {
            idMongoConfirmado = destinoApi.criar(canonico);
        } else {
            idMongoConfirmado = destinoApi.atualizar(idMongoAtual, canonico);
        }

        mapeamentoRepositorio.registrarOuAtualizar(
                ENTIDADE_TECNICO, evento.getIdSql(), idMongoConfirmado, hash);
        antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_API, hash);
        return true;
    }

    private boolean sincronizarParaSqlite(EventoCrud evento, TecnicoCanonico canonico, String hash) {
        Optional<MapeamentoId> mapeamento = mapeamentoRepositorio.buscarPorEntidadeEIdMongo(
                ENTIDADE_TECNICO, evento.getIdMongo());

        if (antiLoopService.deveBloquearEvento(evento, EventoCrud.ORIGEM_DESKTOP, mapeamento, hash)) {
            return false;
        }

        if (OperacaoOutbox.EXCLUSAO.name().equalsIgnoreCase(evento.getOperacao())) {
            Integer idSql = mapeamento.map(MapeamentoId::getIdSql).orElse(evento.getIdSql());
            if (idSql != null) {
                tecnicoRepositorio.removerPorId(idSql);
                mapeamentoRepositorio.registrarOuAtualizar(
                        ENTIDADE_TECNICO, idSql, evento.getIdMongo(), "EXCLUIDO:" + hash);
                antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_DESKTOP, hash);
                return true;
            }
            return false;
        }

        Optional<Tecnico> existenteSql = mapeamento
                .map(MapeamentoId::getIdSql)
                .flatMap(tecnicoRepositorio::buscarPorId)
                .or(() -> tecnicoRepositorio.buscarPorRegistroProfissional(canonico.getRegistroProfissional()));

        Tecnico persistido;
        if (existenteSql.isPresent()) {
            Tecnico atual = existenteSql.get();
            atual.setNome(canonico.getNome());
            atual.setEspecialidade(canonico.getEspecialidade());
            atual.setRegistroProfissional(canonico.getRegistroProfissional());
            atual.setAtivo(canonico.isAtivo());
            persistido = tecnicoRepositorio.atualizar(atual);
        } else {
            Tecnico novo = canonico.paraTecnicoSql();
            novo.setId(null);
            persistido = tecnicoRepositorio.criar(novo);
        }

        mapeamentoRepositorio.registrarOuAtualizar(
                ENTIDADE_TECNICO, persistido.getId(), evento.getIdMongo(), hash);
        antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_DESKTOP, hash);
        return true;
    }
}
