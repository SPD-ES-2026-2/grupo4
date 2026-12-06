package br.ufg.inf.ordemsync.integrador.mapeamento;

import br.ufg.inf.ordemsync.orm.PersistenciaException;
import br.ufg.inf.ordemsync.orm.RepositorioGenerico;
import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;

/**
 * Repositorio ORMLite para consulta e manutencao da tabela {@code mapeamento_ids} no SQLite.
 */
public class MapeamentoIdRepositorio extends RepositorioGenerico<MapeamentoId, Integer> {

    /**
     * Cria o repositorio conectado a fonte de conexoes SQLite informada.
     *
     * @param connectionSource fonte de conexoes SQLite
     */
    public MapeamentoIdRepositorio(ConnectionSource connectionSource) {
        super(connectionSource, MapeamentoId.class);
    }

    /**
     * Busca o mapeamento correspondente a uma entidade pelo identificador SQLite.
     *
     * @param entidade nome logico da entidade
     * @param idSql    chave primaria no SQLite
     * @return {@link Optional} com o mapeamento encontrado ou vazio
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public Optional<MapeamentoId> buscarPorEntidadeEIdSql(String entidade, Integer idSql) {
        if (idSql == null) {
            return Optional.empty();
        }
        try {
            QueryBuilder<MapeamentoId, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("entidade", entidade).and().eq("id_sql", idSql);
            return Optional.ofNullable(consulta.queryForFirst());
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao buscar mapeamento para " + entidade + " com idSql=" + idSql, e);
        }
    }

    /**
     * Busca o mapeamento correspondente a uma entidade pelo identificador MongoDB.
     *
     * @param entidade nome logico da entidade
     * @param idMongo  ObjectId do documento no MongoDB
     * @return {@link Optional} com o mapeamento encontrado ou vazio
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public Optional<MapeamentoId> buscarPorEntidadeEIdMongo(String entidade, String idMongo) {
        if (idMongo == null || idMongo.isBlank()) {
            return Optional.empty();
        }
        try {
            QueryBuilder<MapeamentoId, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("entidade", entidade).and().eq("id_mongo", idMongo);
            return Optional.ofNullable(consulta.queryForFirst());
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao buscar mapeamento para " + entidade + " com idMongo=" + idMongo, e);
        }
    }

    /**
     * Insere um novo mapeamento ou atualiza o registro existente encontrado por {@code idSql} ou {@code idMongo}.
     *
     * @param entidade   nome logico da entidade
     * @param idSql      identificador no SQLite
     * @param idMongo    identificador no MongoDB
     * @param ultimoHash hash SHA-256 do ultimo payload sincronizado
     * @return mapeamento persistido
     */
    public MapeamentoId registrarOuAtualizar(
            String entidade, Integer idSql, String idMongo, String ultimoHash) {
        Optional<MapeamentoId> existente = buscarPorEntidadeEIdSql(entidade, idSql);
        if (existente.isEmpty()) {
            existente = buscarPorEntidadeEIdMongo(entidade, idMongo);
        }

        if (existente.isPresent()) {
            MapeamentoId registro = existente.get();
            if (idSql != null) {
                registro.setIdSql(idSql);
            }
            if (idMongo != null && !idMongo.isBlank()) {
                registro.setIdMongo(idMongo);
            }
            registro.setUltimoHash(ultimoHash);
            registro.setAtualizadoEm(Instant.now().toString());
            return atualizar(registro);
        }

        return criar(new MapeamentoId(entidade, idSql, idMongo, ultimoHash));
    }
}
