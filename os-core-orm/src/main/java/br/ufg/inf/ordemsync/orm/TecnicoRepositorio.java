package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio ORMLite para operacoes de persistencia e consulta de {@link Tecnico}.
 */
public class TecnicoRepositorio extends RepositorioGenerico<Tecnico, Integer> {

    /**
     * Cria o repositorio de tecnicos conectado a fonte de conexoes informada.
     *
     * @param connectionSource fonte de conexoes SQLite
     */
    public TecnicoRepositorio(ConnectionSource connectionSource) {
        super(connectionSource, Tecnico.class);
    }

    /**
     * Busca um tecnico pelo numero de registro profissional unico.
     *
     * @param registroProfissional registro profissional exato
     * @return {@link Optional} contendo o tecnico encontrado ou vazio
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public Optional<Tecnico> buscarPorRegistroProfissional(String registroProfissional) {
        try {
            QueryBuilder<Tecnico, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("registro_profissional", registroProfissional);
            return Optional.ofNullable(consulta.queryForFirst());
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao buscar tecnico por registro profissional: " + registroProfissional, e);
        }
    }

    /**
     * Pesquisa tecnicos cujo nome contenha o termo informado.
     *
     * @param termo trecho do nome a pesquisar
     * @return lista de tecnicos correspondentes ordenada alfabeticamente por nome
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<Tecnico> buscarPorNomeContendo(String termo) {
        try {
            QueryBuilder<Tecnico, Integer> consulta = getDao().queryBuilder();
            consulta.where().like("nome", "%" + termo + "%");
            consulta.orderBy("nome", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao pesquisar tecnicos por nome: " + termo, e);
        }
    }

    /**
     * Lista apenas os tecnicos com status ativo ordenados por nome.
     *
     * @return lista de tecnicos disponiveis
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<Tecnico> listarAtivos() {
        try {
            QueryBuilder<Tecnico, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("ativo", true);
            consulta.orderBy("nome", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar tecnicos ativos", e);
        }
    }

    /**
     * Lista todos os tecnicos ordenados alfabeticamente por nome.
     *
     * @return lista ordenada de tecnicos
     * @throws PersistenciaException caso ocorra erro SQL na listagem
     */
    public List<Tecnico> listarOrdenadosPorNome() {
        try {
            QueryBuilder<Tecnico, Integer> consulta = getDao().queryBuilder();
            consulta.orderBy("nome", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar tecnicos ordenados por nome", e);
        }
    }
}
