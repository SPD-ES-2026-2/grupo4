package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio ORMLite para operacoes de persistencia e consulta de {@link Cliente}.
 */
public class ClienteRepositorio extends RepositorioGenerico<Cliente, Integer> {

    /**
     * Cria o repositorio de clientes conectado a fonte de conexoes informada.
     *
     * @param connectionSource fonte de conexoes SQLite
     */
    public ClienteRepositorio(ConnectionSource connectionSource) {
        super(connectionSource, Cliente.class);
    }

    /**
     * Busca um cliente pelo documento (CPF ou CNPJ).
     *
     * @param documento documento exato do cliente
     * @return {@link Optional} contendo o cliente encontrado ou vazio
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public Optional<Cliente> buscarPorDocumento(String documento) {
        try {
            QueryBuilder<Cliente, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("documento", documento);
            return Optional.ofNullable(consulta.queryForFirst());
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao buscar cliente por documento: " + documento, e);
        }
    }

    /**
     * Pesquisa clientes cujo nome contenha o termo informado (sem diferenciar maiusculas/minusculas).
     *
     * @param termo trecho do nome a pesquisar
     * @return lista de clientes correspondentes ordenada por nome
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<Cliente> buscarPorNomeContendo(String termo) {
        try {
            QueryBuilder<Cliente, Integer> consulta = getDao().queryBuilder();
            consulta.where().like("nome", "%" + termo + "%");
            consulta.orderBy("nome", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao pesquisar clientes por nome: " + termo, e);
        }
    }

    /**
     * Lista todos os clientes ordenados alfabeticamente por nome.
     *
     * @return lista ordenada de clientes
     * @throws PersistenciaException caso ocorra erro SQL na listagem
     */
    public List<Cliente> listarOrdenadosPorNome() {
        try {
            QueryBuilder<Cliente, Integer> consulta = getDao().queryBuilder();
            consulta.orderBy("nome", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar clientes ordenados por nome", e);
        }
    }
}
