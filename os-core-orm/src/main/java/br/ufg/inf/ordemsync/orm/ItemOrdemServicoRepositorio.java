package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.stmt.DeleteBuilder;
import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio ORMLite para a entidade associativa {@link ItemOrdemServico} (relacao N:M entre
 * {@link OrdemServico} e {@link CatalogoItem}). Recalcula automaticamente o {@code subtotal}
 * do item e o {@code valorTotal} da {@link OrdemServico} proprietaria em cada operacao de escrita.
 */
public class ItemOrdemServicoRepositorio extends RepositorioGenerico<ItemOrdemServico, Integer> {

    private final OrdemServicoRepositorio ordemServicoRepositorio;

    /**
     * Cria o repositorio de itens da OS inicializando internamente um {@link OrdemServicoRepositorio}.
     *
     * @param connectionSource fonte de conexoes SQLite
     */
    public ItemOrdemServicoRepositorio(ConnectionSource connectionSource) {
        this(connectionSource, new OrdemServicoRepositorio(connectionSource));
    }

    /**
     * Cria o repositorio de itens da OS reutilizando uma instancia de {@link OrdemServicoRepositorio}.
     *
     * @param connectionSource        fonte de conexoes SQLite
     * @param ordemServicoRepositorio repositorio utilizado para persistir o recalculo de {@code valorTotal}
     */
    public ItemOrdemServicoRepositorio(
            ConnectionSource connectionSource,
            OrdemServicoRepositorio ordemServicoRepositorio) {
        super(connectionSource, ItemOrdemServico.class);
        this.ordemServicoRepositorio = ordemServicoRepositorio;
    }

    /**
     * Insere um item na ordem de servico, calculando automaticamente seu subtotal e recalculando
     * o {@code valorTotal} da {@link OrdemServico} associada no SQLite.
     *
     * @param entidade item da ordem de servico a inserir
     * @return item persistido com ID e subtotal atualizados
     * @throws PersistenciaException caso ocorra erro SQL na operacao
     */
    @Override
    public ItemOrdemServico criar(ItemOrdemServico entidade) {
        entidade.recalcularSubtotal();
        ItemOrdemServico criado = super.criar(entidade);
        if (criado.getOrdemServico() != null && criado.getOrdemServico().getId() != null) {
            recalcularValorTotalOrdem(criado.getOrdemServico().getId());
        }
        return criado;
    }

    /**
     * Atualiza um item existente da ordem de servico, recalculando seu subtotal e o {@code valorTotal}
     * da {@link OrdemServico} associada.
     *
     * @param entidade item com campos atualizados
     * @return item atualizado
     * @throws PersistenciaException caso ocorra erro SQL na operacao
     */
    @Override
    public ItemOrdemServico atualizar(ItemOrdemServico entidade) {
        entidade.recalcularSubtotal();
        ItemOrdemServico atualizado = super.atualizar(entidade);
        if (atualizado.getOrdemServico() != null && atualizado.getOrdemServico().getId() != null) {
            recalcularValorTotalOrdem(atualizado.getOrdemServico().getId());
        }
        return atualizado;
    }

    /**
     * Insere ou atualiza um item da ordem de servico e recalcula o {@code valorTotal} da OS.
     *
     * @param entidade item a salvar
     * @return item persistido
     * @throws PersistenciaException caso ocorra erro SQL na operacao
     */
    @Override
    public ItemOrdemServico salvar(ItemOrdemServico entidade) {
        entidade.recalcularSubtotal();
        ItemOrdemServico salvo = super.salvar(entidade);
        if (salvo.getOrdemServico() != null && salvo.getOrdemServico().getId() != null) {
            recalcularValorTotalOrdem(salvo.getOrdemServico().getId());
        }
        return salvo;
    }

    /**
     * Remove um item pelo ID e recalcula automaticamente o {@code valorTotal} da {@link OrdemServico}
     * a qual ele pertencia.
     *
     * @param id identificador do item
     * @return {@code true} se o item existia e foi removido
     * @throws PersistenciaException caso ocorra erro SQL na operacao
     */
    @Override
    public boolean removerPorId(Integer id) {
        Optional<ItemOrdemServico> existente = buscarPorId(id);
        boolean removido = super.removerPorId(id);
        if (removido && existente.isPresent()
                && existente.get().getOrdemServico() != null
                && existente.get().getOrdemServico().getId() != null) {
            recalcularValorTotalOrdem(existente.get().getOrdemServico().getId());
        }
        return removido;
    }

    /**
     * Lista todos os itens vinculados a uma ordem de servico especifica.
     *
     * @param ordemServicoId identificador da ordem de servico no SQLite
     * @return lista de itens ordenada pelo identificador de insercao
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<ItemOrdemServico> listarPorOrdemServicoId(Integer ordemServicoId) {
        try {
            QueryBuilder<ItemOrdemServico, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("ordem_servico_id", ordemServicoId);
            consulta.orderBy("id", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao listar itens da ordem de servico ID " + ordemServicoId, e);
        }
    }

    /**
     * Lista todos os registros associativos que referenciam um determinado item de catalogo.
     *
     * @param catalogoItemId identificador do item de catalogo no SQLite
     * @return lista de vinculos em ordens de servico
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<ItemOrdemServico> listarPorCatalogoItemId(Integer catalogoItemId) {
        try {
            QueryBuilder<ItemOrdemServico, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("catalogo_item_id", catalogoItemId);
            consulta.orderBy("id", true);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao listar utilizacoes do item de catalogo ID " + catalogoItemId, e);
        }
    }

    /**
     * Remove todos os itens associados a uma ordem de servico (ex.: antes da exclusao da OS).
     *
     * @param ordemServicoId identificador da ordem de servico
     * @return quantidade de registros removidos
     * @throws PersistenciaException caso ocorra erro SQL na remocao
     */
    public int removerPorOrdemServicoId(Integer ordemServicoId) {
        try {
            DeleteBuilder<ItemOrdemServico, Integer> delete = getDao().deleteBuilder();
            delete.where().eq("ordem_servico_id", ordemServicoId);
            return delete.delete();
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Falha ao remover itens da ordem de servico ID " + ordemServicoId, e);
        }
    }

    /**
     * Recalcula e persiste o {@code valorTotal} da {@link OrdemServico} a partir da soma dos
     * subtotais de todos os seus {@link ItemOrdemServico} atualmente gravados no SQLite.
     *
     * @param ordemServicoId identificador da ordem de servico
     * @return novo valor total persistido na ordem de servico
     * @throws PersistenciaException caso ocorra erro SQL na atualizacao
     */
    public Double recalcularValorTotalOrdem(Integer ordemServicoId) {
        Optional<OrdemServico> ordemOpt = ordemServicoRepositorio.buscarPorId(ordemServicoId);
        if (ordemOpt.isEmpty()) {
            return 0.0;
        }
        OrdemServico ordem = ordemOpt.get();
        List<ItemOrdemServico> itens = listarPorOrdemServicoId(ordemServicoId);
        Double novoTotal = ordem.recalcularValorTotal(itens);
        ordemServicoRepositorio.atualizar(ordem);
        return novoTotal;
    }
}
