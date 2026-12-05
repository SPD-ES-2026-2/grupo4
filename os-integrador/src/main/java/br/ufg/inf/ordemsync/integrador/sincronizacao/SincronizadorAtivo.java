package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.AtivoCanonico;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.redis.PublicadorEventos;
import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.EventoOutbox;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Orquestra a sincronizacao bidirecional da entidade Ativo utilizando o canal Redis
 * {@code ordemsync:ativos}, a tabela {@code EventoOutbox}, a tabela {@code MapeamentoId}
 * e o servico {@link AntiLoopHashService}.
 */
public class SincronizadorAtivo {

    /** Nome logico da entidade sincronizada por este componente. */
    public static final String ENTIDADE_ATIVO = "ATIVO";

    private final AtivoRepositorio ativoRepositorio;
    private final ClienteRepositorio clienteRepositorio;
    private final OutboxRepositorio outboxRepositorio;
    private final MapeamentoIdRepositorio mapeamentoRepositorio;
    private final PublicadorEventos publicador;
    private final DestinoApiAtivo destinoApi;
    private final AntiLoopHashService antiLoopService;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o sincronizador de ativos com todos os colaboradores necessarios.
     *
     * @param ativoRepositorio      repositorio SQLite de ativos
     * @param clienteRepositorio    repositorio SQLite de clientes para resolucao da chave estrangeira 1:N
     * @param outboxRepositorio     repositorio SQLite de eventos outbox
     * @param mapeamentoRepositorio repositorio SQLite de correlacao de IDs
     * @param publicador            publicador de mensagens no canal Redis
     * @param destinoApi            cliente HTTP para gravacao na {@code os-api}
     * @param antiLoopService       servico de hash SHA-256 e bloqueio anti-loop
     */
    public SincronizadorAtivo(
            AtivoRepositorio ativoRepositorio,
            ClienteRepositorio clienteRepositorio,
            OutboxRepositorio outboxRepositorio,
            MapeamentoIdRepositorio mapeamentoRepositorio,
            PublicadorEventos publicador,
            DestinoApiAtivo destinoApi,
            AntiLoopHashService antiLoopService) {
        this.ativoRepositorio = ativoRepositorio;
        this.clienteRepositorio = clienteRepositorio;
        this.outboxRepositorio = outboxRepositorio;
        this.mapeamentoRepositorio = mapeamentoRepositorio;
        this.publicador = publicador;
        this.destinoApi = destinoApi;
        this.antiLoopService = antiLoopService;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Le eventos pendentes da entidade {@value #ENTIDADE_ATIVO} em {@code eventos_outbox}
     * e publica no canal {@value CanaisRedis#CANAL_ATIVOS}.
     *
     * @return quantidade de eventos publicados com sucesso
     */
    public int processarOutboxPendentes() {
        List<EventoOutbox> pendentes = outboxRepositorio.listarPendentes();
        int publicados = 0;

        for (EventoOutbox eventoOutbox : pendentes) {
            if (!ENTIDADE_ATIVO.equalsIgnoreCase(eventoOutbox.getEntidade())) {
                continue;
            }
            try {
                Ativo ativoSql = objectMapper.readValue(eventoOutbox.getPayloadJson(), Ativo.class);
                Optional<MapeamentoId> mapAtivo = mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                        ENTIDADE_ATIVO, eventoOutbox.getIdEntidade());
                String idMongo = mapAtivo.map(MapeamentoId::getIdMongo).orElse(null);

                Integer idClienteSql = ativoSql.getCliente() != null ? ativoSql.getCliente().getId() : null;
                String clienteIdMongo = idClienteSql != null
                        ? mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                                SincronizadorCliente.ENTIDADE_CLIENTE, idClienteSql)
                                .map(MapeamentoId::getIdMongo)
                                .orElse(null)
                        : null;

                AtivoCanonico canonico = AtivoCanonico.deAtivoSql(ativoSql, idMongo, clienteIdMongo);
                canonico.setIdSql(eventoOutbox.getIdEntidade());
                String hash = canonico.calcularHashSha256();

                EventoCrud eventoCrud = EventoCrud.criar(
                        EventoCrud.ORIGEM_DESKTOP,
                        ENTIDADE_ATIVO,
                        eventoOutbox.getOperacao().name(),
                        eventoOutbox.getIdEntidade(),
                        idMongo,
                        hash,
                        canonico.paraJson());

                publicador.publicar(CanaisRedis.CANAL_ATIVOS, eventoCrud.paraJson());
                outboxRepositorio.marcarComoEnviado(eventoOutbox.getId());
                publicados++;
            } catch (Exception e) {
                outboxRepositorio.registrarFalhaEnvio(eventoOutbox.getId());
            }
        }
        return publicados;
    }

    /**
     * Processa uma mensagem JSON recebida do canal {@value CanaisRedis#CANAL_ATIVOS},
     * aplicando o bloqueio anti-loop SHA-256 antes de gravar no destino correspondente.
     *
     * @param mensagemJson conteudo JSON de um {@link EventoCrud}
     * @return {@code true} se a mensagem foi aplicada ao destino, {@code false} se ignorada ou bloqueada
     */
    public boolean processarMensagemRecebida(String mensagemJson) {
        EventoCrud evento = EventoCrud.deJson(mensagemJson);
        if (!ENTIDADE_ATIVO.equalsIgnoreCase(evento.getEntidade())) {
            return false;
        }

        AtivoCanonico canonico = AtivoCanonico.deJson(evento.getPayloadJson());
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

    private boolean sincronizarParaApi(EventoCrud evento, AtivoCanonico canonico, String hash) {
        if (destinoApi == null) {
            return false;
        }
        Optional<MapeamentoId> existente = mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                ENTIDADE_ATIVO, evento.getIdSql());

        if (antiLoopService.deveBloquearEvento(evento, EventoCrud.ORIGEM_API, existente, hash)) {
            return false;
        }

        if (OperacaoOutbox.EXCLUSAO.name().equalsIgnoreCase(evento.getOperacao())) {
            String idMongo = existente.map(MapeamentoId::getIdMongo).orElse(evento.getIdMongo());
            if (idMongo != null && !idMongo.isBlank()) {
                destinoApi.remover(idMongo);
                mapeamentoRepositorio.registrarOuAtualizar(
                        ENTIDADE_ATIVO, evento.getIdSql(), idMongo, "EXCLUIDO:" + hash);
                antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_API, hash);
                return true;
            }
            return false;
        }

        if ((canonico.getClienteIdMongo() == null || canonico.getClienteIdMongo().isBlank())
                && canonico.getClienteIdSql() != null) {
            mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                            SincronizadorCliente.ENTIDADE_CLIENTE, canonico.getClienteIdSql())
                    .map(MapeamentoId::getIdMongo)
                    .ifPresent(canonico::setClienteIdMongo);
        }

        String idMongoAtual = existente.map(MapeamentoId::getIdMongo).orElse(evento.getIdMongo());
        String idMongoConfirmado;
        if (idMongoAtual == null || idMongoAtual.isBlank()) {
            idMongoConfirmado = destinoApi.criar(canonico);
        } else {
            idMongoConfirmado = destinoApi.atualizar(idMongoAtual, canonico);
        }

        mapeamentoRepositorio.registrarOuAtualizar(
                ENTIDADE_ATIVO, evento.getIdSql(), idMongoConfirmado, hash);
        antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_API, hash);
        return true;
    }

    private boolean sincronizarParaSqlite(EventoCrud evento, AtivoCanonico canonico, String hash) {
        Optional<MapeamentoId> mapeamento = mapeamentoRepositorio.buscarPorEntidadeEIdMongo(
                ENTIDADE_ATIVO, evento.getIdMongo());

        if (antiLoopService.deveBloquearEvento(evento, EventoCrud.ORIGEM_DESKTOP, mapeamento, hash)) {
            return false;
        }

        if (OperacaoOutbox.EXCLUSAO.name().equalsIgnoreCase(evento.getOperacao())) {
            Integer idSql = mapeamento.map(MapeamentoId::getIdSql).orElse(evento.getIdSql());
            if (idSql != null) {
                ativoRepositorio.removerPorId(idSql);
                mapeamentoRepositorio.registrarOuAtualizar(
                        ENTIDADE_ATIVO, idSql, evento.getIdMongo(), "EXCLUIDO:" + hash);
                antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_DESKTOP, hash);
                return true;
            }
            return false;
        }

        Optional<Cliente> clienteSql = resolverClienteSql(canonico);
        if (clienteSql.isEmpty()) {
            return false;
        }

        Optional<Ativo> existenteSql = mapeamento
                .map(MapeamentoId::getIdSql)
                .flatMap(ativoRepositorio::buscarPorId)
                .or(() -> ativoRepositorio.buscarPorIdentificadorUnico(canonico.getIdentificadorUnico()));

        Ativo persistido;
        if (existenteSql.isPresent()) {
            Ativo atual = existenteSql.get();
            atual.setCliente(clienteSql.get());
            atual.setCategoria(resolverCategoria(canonico.getCategoria()));
            atual.setIdentificadorUnico(canonico.getIdentificadorUnico());
            atual.setMarca(canonico.getMarca());
            atual.setModelo(canonico.getModelo());
            atual.setDescricaoResumida(canonico.getDescricaoResumida());
            persistido = ativoRepositorio.atualizar(atual);
        } else {
            Ativo novo = canonico.paraAtivoSql(clienteSql.get());
            novo.setId(null);
            persistido = ativoRepositorio.criar(novo);
        }

        mapeamentoRepositorio.registrarOuAtualizar(
                ENTIDADE_ATIVO, persistido.getId(), evento.getIdMongo(), hash);
        antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_DESKTOP, hash);
        return true;
    }

    private Optional<Cliente> resolverClienteSql(AtivoCanonico canonico) {
        if (canonico.getClienteIdSql() != null) {
            Optional<Cliente> porIdSql = clienteRepositorio.buscarPorId(canonico.getClienteIdSql());
            if (porIdSql.isPresent()) {
                return porIdSql;
            }
        }
        if (canonico.getClienteIdMongo() != null && !canonico.getClienteIdMongo().isBlank()) {
            return mapeamentoRepositorio.buscarPorEntidadeEIdMongo(
                            SincronizadorCliente.ENTIDADE_CLIENTE, canonico.getClienteIdMongo())
                    .map(MapeamentoId::getIdSql)
                    .flatMap(clienteRepositorio::buscarPorId);
        }
        return Optional.empty();
    }

    private CategoriaAtivo resolverCategoria(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return CategoriaAtivo.SERVICO_GERAL;
        }
        try {
            return CategoriaAtivo.valueOf(codigo.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return CategoriaAtivo.SERVICO_GERAL;
        }
    }
}
