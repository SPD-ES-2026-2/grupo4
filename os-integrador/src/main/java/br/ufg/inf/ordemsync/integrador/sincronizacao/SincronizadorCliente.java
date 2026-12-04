package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.ClienteCanonico;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.redis.PublicadorEventos;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.EventoOutbox;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

/**
 * Orquestra a sincronizacao bidirecional da entidade Cliente utilizando o canal Redis
 * {@code ordemsync:clientes}, a tabela local {@code EventoOutbox}, a tabela {@code MapeamentoId}
 * e o servico centralizado {@link AntiLoopHashService}.
 */
public class SincronizadorCliente {

    /** Nome logico da entidade sincronizada por este componente. */
    public static final String ENTIDADE_CLIENTE = "CLIENTE";

    private final ClienteRepositorio clienteRepositorio;
    private final OutboxRepositorio outboxRepositorio;
    private final MapeamentoIdRepositorio mapeamentoRepositorio;
    private final PublicadorEventos publicador;
    private final DestinoApiCliente destinoApi;
    private final AntiLoopHashService antiLoopService;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o sincronizador utilizando uma instancia padrao de {@link AntiLoopHashService}.
     *
     * @param clienteRepositorio    repositorio SQLite de clientes
     * @param outboxRepositorio     repositorio SQLite de eventos outbox
     * @param mapeamentoRepositorio repositorio SQLite de correlacao de IDs
     * @param publicador            publicador de mensagens no canal Redis
     * @param destinoApi            cliente HTTP para gravacao na {@code os-api} (pode ser {@code null} em modo somente leitura)
     */
    public SincronizadorCliente(
            ClienteRepositorio clienteRepositorio,
            OutboxRepositorio outboxRepositorio,
            MapeamentoIdRepositorio mapeamentoRepositorio,
            PublicadorEventos publicador,
            DestinoApiCliente destinoApi) {
        this(clienteRepositorio, outboxRepositorio, mapeamentoRepositorio, publicador, destinoApi,
                new AntiLoopHashService());
    }

    /**
     * Inicializa o sincronizador com todos os colaboradores e instancia compartilhada de {@link AntiLoopHashService}.
     *
     * @param clienteRepositorio    repositorio SQLite de clientes
     * @param outboxRepositorio     repositorio SQLite de eventos outbox
     * @param mapeamentoRepositorio repositorio SQLite de correlacao de IDs
     * @param publicador            publicador de mensagens no canal Redis
     * @param destinoApi            cliente HTTP para gravacao na {@code os-api}
     * @param antiLoopService       servico centralizado de hash SHA-256 e bloqueio anti-loop
     */
    public SincronizadorCliente(
            ClienteRepositorio clienteRepositorio,
            OutboxRepositorio outboxRepositorio,
            MapeamentoIdRepositorio mapeamentoRepositorio,
            PublicadorEventos publicador,
            DestinoApiCliente destinoApi,
            AntiLoopHashService antiLoopService) {
        this.clienteRepositorio = clienteRepositorio;
        this.outboxRepositorio = outboxRepositorio;
        this.mapeamentoRepositorio = mapeamentoRepositorio;
        this.publicador = publicador;
        this.destinoApi = destinoApi;
        this.antiLoopService = antiLoopService;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Le os eventos pendentes da entidade Cliente na tabela {@code eventos_outbox} e os publica
     * no canal {@value CanaisRedis#CANAL_CLIENTES} no formato {@link EventoCrud}.
     *
     * @return quantidade de eventos publicados com sucesso nesta execucao
     */
    public int processarOutboxPendentes() {
        List<EventoOutbox> pendentes = outboxRepositorio.listarPendentes();
        int publicados = 0;

        for (EventoOutbox eventoOutbox : pendentes) {
            if (!ENTIDADE_CLIENTE.equalsIgnoreCase(eventoOutbox.getEntidade())) {
                continue;
            }
            try {
                Cliente clienteSql = objectMapper.readValue(eventoOutbox.getPayloadJson(), Cliente.class);
                Optional<MapeamentoId> mapeamento = mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                        ENTIDADE_CLIENTE, eventoOutbox.getIdEntidade());
                String idMongo = mapeamento.map(MapeamentoId::getIdMongo).orElse(null);

                ClienteCanonico canonico = ClienteCanonico.deClienteSql(clienteSql, idMongo);
                canonico.setIdSql(eventoOutbox.getIdEntidade());
                String hash = canonico.calcularHashSha256();

                EventoCrud eventoCrud = EventoCrud.criar(
                        EventoCrud.ORIGEM_DESKTOP,
                        ENTIDADE_CLIENTE,
                        eventoOutbox.getOperacao().name(),
                        eventoOutbox.getIdEntidade(),
                        idMongo,
                        hash,
                        canonico.paraJson());

                publicador.publicar(CanaisRedis.CANAL_CLIENTES, eventoCrud.paraJson());
                outboxRepositorio.marcarComoEnviado(eventoOutbox.getId());
                publicados++;
            } catch (Exception e) {
                outboxRepositorio.registrarFalhaEnvio(eventoOutbox.getId());
            }
        }
        return publicados;
    }

    /**
     * Processa uma mensagem JSON recebida do canal {@value CanaisRedis#CANAL_CLIENTES}.
     * Aplica controle anti-loop comparando o hash SHA-256 recebido com o {@code ultimoHash}
     * armazenado em {@link MapeamentoId} e bloqueando retornos a propria origem.
     *
     * @param mensagemJson conteudo JSON de um {@link EventoCrud}
     * @return {@code true} se a mensagem produziu alteracao sincronizada, {@code false} se ignorada
     */
    public boolean processarMensagemRecebida(String mensagemJson) {
        EventoCrud evento = EventoCrud.deJson(mensagemJson);
        if (!ENTIDADE_CLIENTE.equalsIgnoreCase(evento.getEntidade())) {
            return false;
        }

        ClienteCanonico canonico = ClienteCanonico.deJson(evento.getPayloadJson());
        String hash = evento.getHashConteudo() != null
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

    private boolean sincronizarParaApi(EventoCrud evento, ClienteCanonico canonico, String hash) {
        if (destinoApi == null) {
            return false;
        }
        Optional<MapeamentoId> existente = mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                ENTIDADE_CLIENTE, evento.getIdSql());

        if (antiLoopService.deveBloquearEvento(evento, EventoCrud.ORIGEM_API, existente, hash)) {
            return false;
        }

        if (OperacaoOutbox.EXCLUSAO.name().equals(evento.getOperacao())) {
            String idMongo = existente.map(MapeamentoId::getIdMongo).orElse(evento.getIdMongo());
            if (idMongo != null && !idMongo.isBlank()) {
                destinoApi.remover(idMongo);
                mapeamentoRepositorio.registrarOuAtualizar(
                        ENTIDADE_CLIENTE, evento.getIdSql(), idMongo, "EXCLUIDO:" + hash);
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
                ENTIDADE_CLIENTE, evento.getIdSql(), idMongoConfirmado, hash);
        antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_API, hash);
        return true;
    }

    private boolean sincronizarParaSqlite(EventoCrud evento, ClienteCanonico canonico, String hash) {
        Optional<MapeamentoId> mapeamento = mapeamentoRepositorio.buscarPorEntidadeEIdMongo(
                ENTIDADE_CLIENTE, evento.getIdMongo());

        if (antiLoopService.deveBloquearEvento(evento, EventoCrud.ORIGEM_DESKTOP, mapeamento, hash)) {
            return false;
        }

        if (OperacaoOutbox.EXCLUSAO.name().equals(evento.getOperacao())) {
            Integer idSql = mapeamento.map(MapeamentoId::getIdSql).orElse(evento.getIdSql());
            if (idSql != null) {
                clienteRepositorio.removerPorId(idSql);
                mapeamentoRepositorio.registrarOuAtualizar(
                        ENTIDADE_CLIENTE, idSql, evento.getIdMongo(), "EXCLUIDO:" + hash);
                antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_DESKTOP, hash);
                return true;
            }
            return false;
        }

        Optional<Cliente> existenteSql = mapeamento
                .map(MapeamentoId::getIdSql)
                .flatMap(clienteRepositorio::buscarPorId)
                .or(() -> clienteRepositorio.buscarPorDocumento(canonico.getDocumento()));

        Cliente persistido;
        if (existenteSql.isPresent()) {
            Cliente atual = existenteSql.get();
            atual.setNome(canonico.getNome());
            atual.setDocumento(canonico.getDocumento());
            atual.setTelefone(canonico.getTelefone());
            atual.setEmail(canonico.getEmail());
            atual.setEndereco(canonico.getEndereco());
            persistido = clienteRepositorio.atualizar(atual);
        } else {
            Cliente novo = canonico.paraClienteSql();
            novo.setId(null);
            persistido = clienteRepositorio.criar(novo);
        }

        mapeamentoRepositorio.registrarOuAtualizar(
                ENTIDADE_CLIENTE, persistido.getId(), evento.getIdMongo(), hash);
        antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_DESKTOP, hash);
        return true;
    }
}
