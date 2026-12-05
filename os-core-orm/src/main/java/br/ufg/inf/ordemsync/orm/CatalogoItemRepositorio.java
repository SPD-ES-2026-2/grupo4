package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.stmt.Where;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio ORMLite especializado para {@link CatalogoItem}, com buscas por codigo unico,
 * filtragem por {@link TipoCatalogoItem} e pesquisa textual por codigo ou nome.
 */
public class CatalogoItemRepositorio extends RepositorioGenerico<CatalogoItem, Integer> {

    /**
     * Cria o repositorio de itens de catalogo conectado a fonte de conexoes informada.
     *
     * @param connectionSource fonte de conexoes SQLite
     */
    public CatalogoItemRepositorio(ConnectionSource connectionSource) {
        super(connectionSource, CatalogoItem.class);
    }

    /**
     * Localiza um item de catalogo pelo seu codigo unico.
     *
     * @param codigo codigo unico do item (ex.: {@code PEC-001})
     * @return {@link Optional} contendo o item encontrado ou vazio
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public Optional<CatalogoItem> buscarPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return Optional.empty();
        }
        try {
            QueryBuilder<CatalogoItem, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("codigo", codigo.trim());
            return Optional.ofNullable(consulta.queryForFirst());
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao buscar item de catalogo por codigo: " + codigo, e);
        }
    }

    /**
     * Lista todos os itens de catalogo de um determinado tipo ordenados por nome.
     *
     * @param tipo tipo desejado ({@link TipoCatalogoItem#PECA} ou {@link TipoCatalogoItem#SERVICO})
     * @return lista ordenada de itens
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<CatalogoItem> buscarPorTipo(TipoCatalogoItem tipo) {
        try {
            QueryBuilder<CatalogoItem, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("tipo", tipo);
            consulta.orderBy("nome", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar itens de catalogo por tipo: " + tipo, e);
        }
    }

    /**
     * Pesquisa itens de catalogo combinando filtro opcional por tipo e trecho de codigo ou nome.
     *
     * @param tipo  tipo opcional do item ({@code null} para todos)
     * @param termo trecho opcional de codigo ou nome
     * @return lista ordenada de itens correspondentes
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<CatalogoItem> buscarPorFiltro(TipoCatalogoItem tipo, String termo) {
        try {
            QueryBuilder<CatalogoItem, Integer> consulta = getDao().queryBuilder();
            boolean temTipo = tipo != null;
            boolean temTermo = termo != null && !termo.isBlank();

            if (temTipo || temTermo) {
                Where<CatalogoItem, Integer> where = consulta.where();
                if (temTipo && temTermo) {
                    String padrao = "%" + termo.trim() + "%";
                    where.and(
                            where.eq("tipo", tipo),
                            where.or(
                                    where.like("codigo", padrao),
                                    where.like("nome", padrao)));
                } else if (temTipo) {
                    where.eq("tipo", tipo);
                } else {
                    String padrao = "%" + termo.trim() + "%";
                    where.or(
                            where.like("codigo", padrao),
                            where.like("nome", padrao));
                }
            }
            consulta.orderBy("nome", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao filtrar itens de catalogo", e);
        }
    }

    /**
     * Lista todos os itens do catalogo em ordem alfabetica por nome.
     *
     * @return lista completa ordenada por nome
     * @throws PersistenciaException caso ocorra erro SQL na listagem
     */
    public List<CatalogoItem> listarOrdenadosPorNome() {
        try {
            QueryBuilder<CatalogoItem, Integer> consulta = getDao().queryBuilder();
            consulta.orderBy("nome", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar itens de catalogo ordenados", e);
        }
    }
}
