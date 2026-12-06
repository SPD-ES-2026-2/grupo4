package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.OrdemServicoCanonica;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.redis.PublicadorEventos;
import br.ufg.inf.ordemsync.orm.EventoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Poller transacional responsavel por ler periodicamente os registros {@code PENDENTE} da tabela
 * {@code eventos_outbox} no SQLite, empacota-los no modelo canonico {@link EventoCrud}, publicar no
 * canal Redis correspondente marcando-os como {@code ENVIADO}, e controlar retries ate o limite
 * configurado antes de sinalizar {@code ERRO}.
 */
public class MonitorOutboxService implements AutoCloseable {

    /** Nome logico da entidade de ordens de servico no outbox. */
    public static final String ENTIDADE_ORDEM_SERVICO = "ORDEM_SERVICO";

    /** Limite padrao de tentativas antes de marcar um evento com falha definitiva. */
    public static final int LIMITE_PADRAO_TENTATIVAS = 5;

    private static final Logger LOGGER = LoggerFactory.getLogger(MonitorOutboxService.class);

    private final OutboxRepositorio outboxRepositorio;
    private final MapeamentoIdRepositorio mapeamentoRepositorio;
    private final PublicadorEventos publicador;
    private final SincronizadorCliente sincronizadorCliente;
    private final SincronizadorAtivo sincronizadorAtivo;
    private final SincronizadorTecnico sincronizadorTecnico;
    private final SincronizadorCatalogo sincronizadorCatalogo;
    private final int limiteTentativas;
    private ScheduledExecutorService agendador;

    /**
     * Inicializa o monitor focado em eventos de {@code ORDEM_SERVICO} com limite padrao de tentativas.
     *
     * @param outboxRepositorio     repositorio SQLite da fila {@code eventos_outbox}
     * @param mapeamentoRepositorio repositorio SQLite de correlacao de IDs
     * @param publicador            publicador de mensagens no barramento Redis
     */
    public MonitorOutboxService(
            OutboxRepositorio outboxRepositorio,
            MapeamentoIdRepositorio mapeamentoRepositorio,
            PublicadorEventos publicador) {
        this(outboxRepositorio, mapeamentoRepositorio, publicador, null, null, null, LIMITE_PADRAO_TENTATIVAS);
    }

    /**
     * Inicializa o monitor com limite customizado de retries para testes ou ajustes operacionais.
     *
     * @param outboxRepositorio     repositorio SQLite da fila {@code eventos_outbox}
     * @param mapeamentoRepositorio repositorio SQLite de correlacao de IDs
     * @param publicador            publicador de mensagens no barramento Redis
     * @param limiteTentativas      numero maximo de tentativas antes de marcar status {@code ERRO}
     */
    public MonitorOutboxService(
            OutboxRepositorio outboxRepositorio,
            MapeamentoIdRepositorio mapeamentoRepositorio,
            PublicadorEventos publicador,
            int limiteTentativas) {
        this(outboxRepositorio, mapeamentoRepositorio, publicador, null, null, null, limiteTentativas);
    }

    /**
     * Inicializa o monitor completo orquestrando clientes, ativos, tecnicos e ordens de servico.
     *
     * @param outboxRepositorio     repositorio SQLite de eventos outbox
     * @param mapeamentoRepositorio repositorio SQLite de correlacao de IDs
     * @param publicador            publicador Redis
     * @param sincronizadorCliente  sincronizador opcional de clientes
     * @param sincronizadorAtivo    sincronizador opcional de ativos
     * @param sincronizadorTecnico  sincronizador opcional de tecnicos
     * @param limiteTentativas      limite de tentativas de retry por evento
     */
    public MonitorOutboxService(
            OutboxRepositorio outboxRepositorio,
            MapeamentoIdRepositorio mapeamentoRepositorio,
            PublicadorEventos publicador,
            SincronizadorCliente sincronizadorCliente,
            SincronizadorAtivo sincronizadorAtivo,
            SincronizadorTecnico sincronizadorTecnico,
            int limiteTentativas) {
        this(
                outboxRepositorio,
                mapeamentoRepositorio,
                publicador,
                sincronizadorCliente,
                sincronizadorAtivo,
                sincronizadorTecnico,
                null,
                limiteTentativas);
    }

    /**
     * Inicializa o monitor completo orquestrando clientes, ativos, tecnicos, catalogo e ordens de servico.
     *
     * @param outboxRepositorio     repositorio SQLite de eventos outbox
     * @param mapeamentoRepositorio repositorio SQLite de correlacao de IDs
     * @param publicador            publicador Redis
     * @param sincronizadorCliente  sincronizador opcional de clientes
     * @param sincronizadorAtivo    sincronizador opcional de ativos
     * @param sincronizadorTecnico  sincronizador opcional de tecnicos
     * @param sincronizadorCatalogo sincronizador opcional do catalogo de pecas e servicos
     * @param limiteTentativas      limite de tentativas de retry por evento
     */
    public MonitorOutboxService(
            OutboxRepositorio outboxRepositorio,
            MapeamentoIdRepositorio mapeamentoRepositorio,
            PublicadorEventos publicador,
            SincronizadorCliente sincronizadorCliente,
            SincronizadorAtivo sincronizadorAtivo,
            SincronizadorTecnico sincronizadorTecnico,
            SincronizadorCatalogo sincronizadorCatalogo,
            int limiteTentativas) {
        this.outboxRepositorio = outboxRepositorio;
        this.mapeamentoRepositorio = mapeamentoRepositorio;
        this.publicador = publicador;
        this.sincronizadorCliente = sincronizadorCliente;
        this.sincronizadorAtivo = sincronizadorAtivo;
        this.sincronizadorTecnico = sincronizadorTecnico;
        this.sincronizadorCatalogo = sincronizadorCatalogo;
        this.limiteTentativas = Math.max(1, limiteTentativas);
    }

    /**
     * Inicia o agendamento periodico de drenagem da tabela {@code eventos_outbox}.
     *
     * @param intervaloSegundos intervalo entre ciclos em segundos
     */
    public void iniciarMonitoramento(long intervaloSegundos) {
        if (agendador != null && !agendador.isShutdown()) {
            return;
        }
        agendador = Executors.newSingleThreadScheduledExecutor();
        agendador.scheduleAtFixedRate(() -> {
            try {
                int enviados = processarCicloPendentes();
                if (enviados > 0) {
                    LOGGER.info("MonitorOutboxService publicou {} eventos pendentes no Redis.", enviados);
                }
            } catch (RuntimeException e) {
                LOGGER.warn("Falha no ciclo de monitoramento do outbox: {}", e.getMessage());
            }
        }, 0, Math.max(1L, intervaloSegundos), TimeUnit.SECONDS);
    }

    /**
     * Executa um ciclo sincrono de leitura e publicacao de todos os eventos {@code PENDENTE}.
     * Eventos publicados com sucesso sao marcados como {@code ENVIADO}; falhas incrementam
     * {@code tentativas} e transitam para {@code ERRO} ao atingir {@code limiteTentativas}.
     *
     * @return total de eventos publicados com sucesso neste ciclo
     */
    public int processarCicloPendentes() {
        int totalPublicados = 0;

        if (sincronizadorCliente != null) {
            totalPublicados += sincronizadorCliente.processarOutboxPendentes();
        }
        if (sincronizadorAtivo != null) {
            totalPublicados += sincronizadorAtivo.processarOutboxPendentes();
        }
        if (sincronizadorTecnico != null) {
            totalPublicados += sincronizadorTecnico.processarOutboxPendentes();
        }
        if (sincronizadorCatalogo != null) {
            totalPublicados += sincronizadorCatalogo.processarOutboxPendentes();
        }

        List<EventoOutbox> pendentes = outboxRepositorio.listarPendentes();
        for (EventoOutbox evento : pendentes) {
            if (!ENTIDADE_ORDEM_SERVICO.equalsIgnoreCase(evento.getEntidade())) {
                continue;
            }
            try {
                publicarEventoOrdemServico(evento);
                outboxRepositorio.marcarComoEnviado(evento.getId());
                totalPublicados++;
            } catch (Exception e) {
                LOGGER.warn("Falha ao publicar evento outbox #{} (OS #{}): {}",
                        evento.getId(), evento.getIdEntidade(), e.getMessage());
                outboxRepositorio.registrarFalhaEnvio(evento.getId(), limiteTentativas);
            }
        }
        return totalPublicados;
    }

    private void publicarEventoOrdemServico(EventoOutbox eventoOutbox) {
        Optional<MapeamentoId> mapOs = mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                ENTIDADE_ORDEM_SERVICO, eventoOutbox.getIdEntidade());
        String idMongoOs = mapOs.map(MapeamentoId::getIdMongo).orElse(null);

        OrdemServicoCanonica canonico = OrdemServicoCanonica.dePayloadOutbox(
                eventoOutbox.getPayloadJson(), idMongoOs, null, null, null);
        canonico.setIdSql(eventoOutbox.getIdEntidade());

        enriquecerIdsMongo(canonico);
        String hash = canonico.calcularHashSha256();

        EventoCrud eventoCrud = EventoCrud.criar(
                EventoCrud.ORIGEM_DESKTOP,
                ENTIDADE_ORDEM_SERVICO,
                eventoOutbox.getOperacao().name(),
                eventoOutbox.getIdEntidade(),
                idMongoOs,
                hash,
                canonico.paraJson());

        publicador.publicar(CanaisRedis.CANAL_OS_ORM_PARA_ODM, eventoCrud.paraJson());
    }

    private void enriquecerIdsMongo(OrdemServicoCanonica canonico) {
        if (canonico.getClienteIdSql() != null) {
            mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                            SincronizadorCliente.ENTIDADE_CLIENTE, canonico.getClienteIdSql())
                    .map(MapeamentoId::getIdMongo)
                    .ifPresent(canonico::setClienteIdMongo);
        }
        if (canonico.getAtivoIdSql() != null) {
            mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                            SincronizadorAtivo.ENTIDADE_ATIVO, canonico.getAtivoIdSql())
                    .map(MapeamentoId::getIdMongo)
                    .ifPresent(canonico::setAtivoIdMongo);
        }
        if (canonico.getTecnicoIdSql() != null) {
            mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                            SincronizadorTecnico.ENTIDADE_TECNICO, canonico.getTecnicoIdSql())
                    .map(MapeamentoId::getIdMongo)
                    .ifPresent(canonico::setTecnicoIdMongo);
        }
        if (canonico.getItens() != null) {
            for (OrdemServicoCanonica.ItemOrdemCanonico item : canonico.getItens()) {
                if (item != null && item.getCatalogoItemIdSql() != null) {
                    mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                                    SincronizadorCatalogo.ENTIDADE_CATALOGO, item.getCatalogoItemIdSql())
                            .map(MapeamentoId::getIdMongo)
                            .ifPresent(item::setCatalogoItemIdMongo);
                }
            }
        }
    }

    /**
     * Encerra o agendador periodico caso tenha sido iniciado.
     */
    @Override
    public void close() {
        if (agendador != null) {
            agendador.shutdownNow();
        }
    }
}
