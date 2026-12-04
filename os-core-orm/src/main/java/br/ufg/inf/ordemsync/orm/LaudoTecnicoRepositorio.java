package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.stmt.DeleteBuilder;
import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Repositorio ORMLite especializado para {@link LaudoTecnico}, gerenciando a navegacao
 * pelo relacionamento 1:1 unico com {@link OrdemServico}.
 */
public class LaudoTecnicoRepositorio extends RepositorioGenerico<LaudoTecnico, Integer> {

    /**
     * Cria o repositorio de laudos tecnicos conectado a fonte de conexoes informada.
     *
     * @param connectionSource fonte de conexoes SQLite
     */
    public LaudoTecnicoRepositorio(ConnectionSource connectionSource) {
        super(connectionSource, LaudoTecnico.class);
    }

    /**
     * Localiza o laudo tecnico unico vinculado a uma ordem de servico.
     *
     * @param ordemServicoId identificador numerico da ordem de servico no SQLite
     * @return {@link Optional} contendo o laudo encontrado ou vazio
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public Optional<LaudoTecnico> buscarPorOrdemServicoId(Integer ordemServicoId) {
        try {
            QueryBuilder<LaudoTecnico, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("ordem_servico_id", ordemServicoId);
            return Optional.ofNullable(consulta.queryForFirst());
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao buscar laudo tecnico da ordem de servico ID " + ordemServicoId, e);
        }
    }

    /**
     * Verifica se ja existe um laudo tecnico emitido para a ordem de servico informada.
     *
     * @param ordemServicoId identificador numerico da ordem de servico
     * @return {@code true} se houver laudo vinculado
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public boolean existeParaOrdemServico(Integer ordemServicoId) {
        return buscarPorOrdemServicoId(ordemServicoId).isPresent();
    }

    /**
     * Remove o laudo tecnico vinculado a uma ordem de servico especifica.
     *
     * @param ordemServicoId identificador numerico da ordem de servico
     * @return {@code true} se algum laudo foi removido
     * @throws PersistenciaException caso ocorra erro SQL na remocao
     */
    public boolean removerPorOrdemServicoId(Integer ordemServicoId) {
        try {
            DeleteBuilder<LaudoTecnico, Integer> remocao = getDao().deleteBuilder();
            remocao.where().eq("ordem_servico_id", ordemServicoId);
            return remocao.delete() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao remover laudo tecnico da ordem de servico ID " + ordemServicoId, e);
        }
    }
}
