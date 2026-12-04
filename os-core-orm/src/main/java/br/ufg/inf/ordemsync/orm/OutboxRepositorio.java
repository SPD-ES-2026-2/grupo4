package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.List;

/**
 * Repositorio ORMLite para gerenciamento da fila transacional de eventos {@link EventoOutbox}.
 */
public class OutboxRepositorio extends RepositorioGenerico<EventoOutbox, Integer> {

    private static final int LIMITE_PADRAO_TENTATIVAS = 5;

    /**
     * Cria o repositorio de eventos outbox associado a fonte de conexoes informada.
     *
     * @param connectionSource fonte de conexoes SQLite
     */
    public OutboxRepositorio(ConnectionSource connectionSource) {
        super(connectionSource, EventoOutbox.class);
    }

    /**
     * Registra um novo evento pendente na fila de outbox.
     *
     * @param entidade    nome da entidade afetada (ex.: {@code CLIENTE})
     * @param idEntidade  identificador da entidade no SQLite
     * @param operacao    operacao executada
     * @param payloadJson payload JSON serializado
     * @return evento criado e persistido
     * @throws PersistenciaException caso ocorra erro SQL ao gravar o evento
     */
    public EventoOutbox registrar(String entidade, Integer idEntidade, OperacaoOutbox operacao, String payloadJson) {
        EventoOutbox evento = new EventoOutbox(entidade, idEntidade, operacao, payloadJson);
        return criar(evento);
    }

    /**
     * Lista todos os eventos com status {@link StatusEnvioOutbox#PENDENTE} em ordem cronologica de insercao.
     *
     * @return lista ordenada de eventos pendentes
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<EventoOutbox> listarPendentes() {
        try {
            QueryBuilder<EventoOutbox, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("status_envio", StatusEnvioOutbox.PENDENTE);
            consulta.orderBy("id", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar eventos pendentes no outbox", e);
        }
    }

    /**
     * Lista eventos associados a uma entidade especifica e seu identificador no SQLite.
     *
     * @param entidade   nome logico da entidade
     * @param idEntidade identificador no SQLite
     * @return lista de eventos encontrados ordenados por identificador
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<EventoOutbox> listarPorEntidadeEId(String entidade, Integer idEntidade) {
        try {
            QueryBuilder<EventoOutbox, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("entidade", entidade).and().eq("id_entidade", idEntidade);
            consulta.orderBy("id", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao listar eventos do outbox para " + entidade + "#" + idEntidade, e);
        }
    }

    /**
     * Marca um evento como enviado com sucesso.
     *
     * @param idEvento identificador do evento
     * @throws PersistenciaException caso o evento nao exista ou ocorra erro SQL
     */
    public void marcarComoEnviado(Integer idEvento) {
        EventoOutbox evento = buscarPorId(idEvento)
                .orElseThrow(() -> new PersistenciaException("Evento outbox nao encontrado: " + idEvento));
        evento.setStatusEnvio(StatusEnvioOutbox.ENVIADO);
        atualizar(evento);
    }

    /**
     * Incrementa o contador de tentativas de um evento que falhou no envio.
     * Ao atingir o limite padrao de tentativas, o status passa para {@link StatusEnvioOutbox#ERRO}.
     *
     * @param idEvento identificador do evento
     * @return evento atualizado apos registrar a falha
     * @throws PersistenciaException caso o evento nao exista ou ocorra erro SQL
     */
    public EventoOutbox registrarFalhaEnvio(Integer idEvento) {
        return registrarFalhaEnvio(idEvento, LIMITE_PADRAO_TENTATIVAS);
    }

    /**
     * Incrementa o contador de tentativas de um evento e marca como erro caso atinja o limite informado.
     *
     * @param idEvento         identificador do evento
     * @param limiteTentativas numero maximo de tentativas antes de marcar como erro definitivo
     * @return evento atualizado
     * @throws PersistenciaException caso o evento nao exista ou ocorra erro SQL
     */
    public EventoOutbox registrarFalhaEnvio(Integer idEvento, int limiteTentativas) {
        EventoOutbox evento = buscarPorId(idEvento)
                .orElseThrow(() -> new PersistenciaException("Evento outbox nao encontrado: " + idEvento));
        int novasTentativas = evento.getTentativas() + 1;
        evento.setTentativas(novasTentativas);
        if (novasTentativas >= limiteTentativas) {
            evento.setStatusEnvio(StatusEnvioOutbox.ERRO);
        }
        return atualizar(evento);
    }
}
