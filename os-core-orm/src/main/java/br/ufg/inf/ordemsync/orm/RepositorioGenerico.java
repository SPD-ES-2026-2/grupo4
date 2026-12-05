package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio base generico sobre ORMLite fornecendo operacoes CRUD padronizadas.
 *
 * @param <T>  tipo da entidade persistida
 * @param <ID> tipo da chave primaria da entidade
 */
public abstract class RepositorioGenerico<T, ID> {

    private final Dao<T, ID> dao;
    private final Class<T> classeEntidade;

    /**
     * Inicializa o DAO ORMLite para a classe de entidade informada.
     *
     * @param connectionSource fonte de conexoes ativa
     * @param classeEntidade   classe da entidade mapeada
     * @throws PersistenciaException caso nao seja possivel criar o DAO
     */
    protected RepositorioGenerico(ConnectionSource connectionSource, Class<T> classeEntidade) {
        this.classeEntidade = classeEntidade;
        try {
            this.dao = DaoManager.createDao(connectionSource, classeEntidade);
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao inicializar DAO para " + classeEntidade.getSimpleName(), e);
        }
    }

    /**
     * Insere um novo registro no banco de dados.
     *
     * @param entidade instancia a persistir
     * @return a propria entidade com a chave primaria preenchida
     * @throws PersistenciaException caso ocorra violacao de restricao ou erro SQL
     */
    public T criar(T entidade) {
        try {
            dao.create(entidade);
            return entidade;
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao criar registro de " + classeEntidade.getSimpleName(), e);
        }
    }

    /**
     * Atualiza um registro existente no banco de dados.
     *
     * @param entidade instancia com os dados atualizados
     * @return a entidade atualizada
     * @throws PersistenciaException caso ocorra erro SQL na atualizacao
     */
    public T atualizar(T entidade) {
        try {
            dao.update(entidade);
            return entidade;
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao atualizar registro de " + classeEntidade.getSimpleName(), e);
        }
    }

    /**
     * Insere ou atualiza a entidade conforme a presenca de identificador ja persistido.
     *
     * @param entidade instancia a salvar
     * @return a entidade persistida
     * @throws PersistenciaException caso ocorra erro SQL na operacao
     */
    public T salvar(T entidade) {
        try {
            dao.createOrUpdate(entidade);
            return entidade;
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao salvar registro de " + classeEntidade.getSimpleName(), e);
        }
    }

    /**
     * Busca uma entidade pela chave primaria.
     *
     * @param id identificador da entidade
     * @return {@link Optional} contendo a entidade encontrada ou vazio caso inexistente
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public Optional<T> buscarPorId(ID id) {
        try {
            return Optional.ofNullable(dao.queryForId(id));
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao buscar " + classeEntidade.getSimpleName() + " por ID " + id, e);
        }
    }

    /**
     * Lista todos os registros persistidos na tabela da entidade.
     *
     * @return lista completa de entidades
     * @throws PersistenciaException caso ocorra erro SQL na listagem
     */
    public List<T> listarTodos() {
        try {
            return dao.queryForAll();
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao listar registros de " + classeEntidade.getSimpleName(), e);
        }
    }

    /**
     * Remove um registro pela chave primaria.
     *
     * @param id identificador do registro a remover
     * @return {@code true} se algum registro foi removido, {@code false} caso contrario
     * @throws PersistenciaException caso ocorra erro SQL na remocao
     */
    public boolean removerPorId(ID id) {
        try {
            return dao.deleteById(id) > 0;
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao remover " + classeEntidade.getSimpleName() + " por ID " + id, e);
        }
    }

    /**
     * Conta o total de registros existentes na tabela.
     *
     * @return quantidade total de linhas
     * @throws PersistenciaException caso ocorra erro SQL na contagem
     */
    public long contar() {
        try {
            return dao.countOf();
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao contar registros de " + classeEntidade.getSimpleName(), e);
        }
    }

    /**
     * Expõe o DAO subjacente para consultas especificas em subclasses.
     *
     * @return instancia de {@link Dao} do ORMLite
     */
    protected Dao<T, ID> getDao() {
        return dao;
    }
}
