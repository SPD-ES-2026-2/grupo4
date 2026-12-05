package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.stmt.Where;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio ORMLite para operacoes de persistencia e consulta de {@link Ativo},
 * incluindo navegacao pelo relacionamento 1:N a partir do identificador do {@link Cliente}.
 */
public class AtivoRepositorio extends RepositorioGenerico<Ativo, Integer> {

    /**
     * Cria o repositorio de ativos conectado a fonte de conexoes informada.
     *
     * @param connectionSource fonte de conexoes SQLite
     */
    public AtivoRepositorio(ConnectionSource connectionSource) {
        super(connectionSource, Ativo.class);
    }

    /**
     * Busca um ativo pelo seu identificador unico (numero de serie, placa ou codigo patrimonial).
     *
     * @param identificadorUnico identificador unico do ativo
     * @return {@link Optional} contendo o ativo encontrado ou vazio
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public Optional<Ativo> buscarPorIdentificadorUnico(String identificadorUnico) {
        try {
            QueryBuilder<Ativo, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("identificador_unico", identificadorUnico);
            return Optional.ofNullable(consulta.queryForFirst());
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao buscar ativo por identificador unico: " + identificadorUnico, e);
        }
    }

    /**
     * Lista todos os ativos vinculados a um cliente especifico (relacao 1:N Cliente -> Ativo).
     *
     * @param clienteId identificador numerico do cliente no SQLite
     * @return lista de ativos pertencentes ao cliente ordenada por modelo
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<Ativo> buscarPorClienteId(Integer clienteId) {
        try {
            QueryBuilder<Ativo, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("cliente_id", clienteId);
            consulta.orderBy("modelo", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao buscar ativos do cliente ID " + clienteId, e);
        }
    }

    /**
     * Lista todos os ativos de uma determinada categoria.
     *
     * @param categoria categoria de classificacao desejada
     * @return lista de ativos da categoria ordenada por modelo
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<Ativo> buscarPorCategoria(CategoriaAtivo categoria) {
        try {
            QueryBuilder<Ativo, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("categoria", categoria);
            consulta.orderBy("modelo", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao buscar ativos por categoria: " + categoria, e);
        }
    }

    /**
     * Pesquisa ativos cujo identificador unico, marca ou modelo contenha o termo informado.
     *
     * @param termo trecho para filtragem textual
     * @return lista de ativos correspondentes ordenada por modelo
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<Ativo> buscarPorTermo(String termo) {
        try {
            String padrao = "%" + termo + "%";
            QueryBuilder<Ativo, Integer> consulta = getDao().queryBuilder();
            Where<Ativo, Integer> where = consulta.where();
            where.or(
                    where.like("identificador_unico", padrao),
                    where.like("marca", padrao),
                    where.like("modelo", padrao));
            consulta.orderBy("modelo", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao pesquisar ativos pelo termo: " + termo, e);
        }
    }

    /**
     * Lista todos os ativos cadastrados ordenados por marca e modelo.
     *
     * @return lista completa de ativos ordenada
     * @throws PersistenciaException caso ocorra erro SQL na listagem
     */
    public List<Ativo> listarOrdenadosPorModelo() {
        try {
            QueryBuilder<Ativo, Integer> consulta = getDao().queryBuilder();
            consulta.orderBy("marca", true);
            consulta.orderBy("modelo", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar ativos ordenados", e);
        }
    }
}
