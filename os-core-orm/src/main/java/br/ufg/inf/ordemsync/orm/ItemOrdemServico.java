package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Entidade associativa que resolve o relacionamento N:M entre {@link OrdemServico} e {@link CatalogoItem}
 * no banco SQLite, armazenando quantidade, valor unitario aplicado, desconto e subtotal calculado.
 */
@DatabaseTable(tableName = "itens_ordem_servico")
public class ItemOrdemServico {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, columnName = "ordem_servico_id")
    private OrdemServico ordemServico;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, columnName = "catalogo_item_id")
    private CatalogoItem catalogoItem;

    @DatabaseField(canBeNull = false)
    private Double quantidade;

    @DatabaseField(columnName = "valor_unitario", canBeNull = false)
    private Double valorUnitario;

    @DatabaseField(canBeNull = false)
    private Double desconto;

    @DatabaseField(canBeNull = false)
    private Double subtotal;

    /**
     * Construtor sem argumentos exigido pelo ORMLite.
     */
    public ItemOrdemServico() {
        this.quantidade = 1.0;
        this.valorUnitario = 0.0;
        this.desconto = 0.0;
        this.subtotal = 0.0;
    }

    /**
     * Cria um novo item associativo entre uma ordem de servico e um item de catalogo,
     * calculando automaticamente o {@code subtotal}.
     *
     * @param ordemServico  ordem de servico proprietaria
     * @param catalogoItem  peca ou servico do catalogo
     * @param quantidade    quantidade aplicada (deve ser maior que zero)
     * @param valorUnitario valor unitario praticado no orcamento (maior ou igual a zero)
     * @param desconto      valor de desconto em reais aplicado ao item (maior ou igual a zero)
     * @throws IllegalArgumentException caso quantidade, valor unitario ou desconto sejam invalidos
     */
    public ItemOrdemServico(
            OrdemServico ordemServico,
            CatalogoItem catalogoItem,
            Double quantidade,
            Double valorUnitario,
            Double desconto) {
        this.ordemServico = ordemServico;
        this.catalogoItem = catalogoItem;
        this.quantidade = quantidade != null ? quantidade : 1.0;
        this.valorUnitario = valorUnitario != null
                ? valorUnitario
                : (catalogoItem != null && catalogoItem.getValorUnitarioPadrao() != null
                        ? catalogoItem.getValorUnitarioPadrao()
                        : 0.0);
        this.desconto = desconto != null ? desconto : 0.0;
        recalcularSubtotal();
    }

    /**
     * Valida os parametros numericos e recalcula o {@code subtotal} usando precisao decimal
     * ({@code max(0.00, quantidade * valorUnitario - desconto)} arredondado em 2 casas).
     *
     * @return subtotal recalculado em reais
     * @throws IllegalArgumentException caso quantidade nao seja positiva ou valores monetarios sejam negativos
     */
    public Double recalcularSubtotal() {
        double qtd = this.quantidade != null ? this.quantidade : 0.0;
        double unitario = this.valorUnitario != null ? this.valorUnitario : 0.0;
        double desc = this.desconto != null ? this.desconto : 0.0;

        if (qtd <= 0.0) {
            throw new IllegalArgumentException("A quantidade do item deve ser maior que zero.");
        }
        if (unitario < 0.0) {
            throw new IllegalArgumentException("O valor unitario do item nao pode ser negativo.");
        }
        if (desc < 0.0) {
            throw new IllegalArgumentException("O desconto do item nao pode ser negativo.");
        }

        BigDecimal bruto = BigDecimal.valueOf(qtd).multiply(BigDecimal.valueOf(unitario));
        BigDecimal liquido = bruto.subtract(BigDecimal.valueOf(desc));
        if (liquido.compareTo(BigDecimal.ZERO) < 0) {
            liquido = BigDecimal.ZERO;
        }
        this.subtotal = liquido.setScale(2, RoundingMode.HALF_UP).doubleValue();
        return this.subtotal;
    }

    /**
     * Retorna o identificador numerico gerado pelo SQLite.
     *
     * @return identificador do item da ordem de servico
     */
    public Integer getId() {
        return id;
    }

    /**
     * Define o identificador numerico do item da ordem de servico.
     *
     * @param id identificador do item
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * Retorna a ordem de servico a qual este item pertence.
     *
     * @return ordem de servico associada
     */
    public OrdemServico getOrdemServico() {
        return ordemServico;
    }

    /**
     * Define a ordem de servico a qual este item pertence.
     *
     * @param ordemServico ordem de servico associada
     */
    public void setOrdemServico(OrdemServico ordemServico) {
        this.ordemServico = ordemServico;
    }

    /**
     * Retorna o item do catalogo referenciado nesta linha do orcamento.
     *
     * @return item do catalogo
     */
    public CatalogoItem getCatalogoItem() {
        return catalogoItem;
    }

    /**
     * Define o item do catalogo referenciado nesta linha do orcamento.
     *
     * @param catalogoItem item do catalogo
     */
    public void setCatalogoItem(CatalogoItem catalogoItem) {
        this.catalogoItem = catalogoItem;
    }

    /**
     * Retorna a quantidade aplicada na ordem de servico.
     *
     * @return quantidade do item
     */
    public Double getQuantidade() {
        return quantidade;
    }

    /**
     * Define a quantidade aplicada e recalcula automaticamente o subtotal quando os demais campos sao validos.
     *
     * @param quantidade quantidade aplicada
     */
    public void setQuantidade(Double quantidade) {
        this.quantidade = quantidade;
        if (this.quantidade != null && this.quantidade > 0
                && this.valorUnitario != null && this.valorUnitario >= 0
                && this.desconto != null && this.desconto >= 0) {
            recalcularSubtotal();
        }
    }

    /**
     * Retorna o valor unitario aplicado em reais.
     *
     * @return valor unitario
     */
    public Double getValorUnitario() {
        return valorUnitario;
    }

    /**
     * Define o valor unitario aplicado e recalcula automaticamente o subtotal quando os demais campos sao validos.
     *
     * @param valorUnitario valor unitario em reais
     */
    public void setValorUnitario(Double valorUnitario) {
        this.valorUnitario = valorUnitario;
        if (this.quantidade != null && this.quantidade > 0
                && this.valorUnitario != null && this.valorUnitario >= 0
                && this.desconto != null && this.desconto >= 0) {
            recalcularSubtotal();
        }
    }

    /**
     * Retorna o desconto absoluto em reais concedido no item.
     *
     * @return desconto em reais
     */
    public Double getDesconto() {
        return desconto;
    }

    /**
     * Define o desconto absoluto em reais e recalcula automaticamente o subtotal quando os demais campos sao validos.
     *
     * @param desconto desconto em reais
     */
    public void setDesconto(Double desconto) {
        this.desconto = desconto;
        if (this.quantidade != null && this.quantidade > 0
                && this.valorUnitario != null && this.valorUnitario >= 0
                && this.desconto != null && this.desconto >= 0) {
            recalcularSubtotal();
        }
    }

    /**
     * Retorna o subtotal liquido calculado do item em reais.
     *
     * @return subtotal em reais
     */
    public Double getSubtotal() {
        return subtotal;
    }

    /**
     * Define o subtotal do item (utilizado pelo ORMLite na hidratacao do registro).
     *
     * @param subtotal subtotal em reais
     */
    public void setSubtotal(Double subtotal) {
        this.subtotal = subtotal;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof ItemOrdemServico that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        Integer osId = ordemServico != null ? ordemServico.getId() : null;
        String codigo = catalogoItem != null ? catalogoItem.getCodigo() : null;
        return "ItemOrdemServico{id=" + id + ", ordemServicoId=" + osId + ", codigo='" + codigo
                + "', quantidade=" + quantidade + ", subtotal=" + subtotal + "}";
    }
}
