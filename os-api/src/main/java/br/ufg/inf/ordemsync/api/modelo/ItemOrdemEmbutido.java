package br.ufg.inf.ordemsync.api.modelo;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Subdocumento embutido em {@link OrdemServicoDocumento#getItens()} representando uma linha do
 * orcamento N:M (peca ou servico) com dados desnormalizados de catalogo, quantidade, valor unitario,
 * desconto e subtotal pre-computado.
 */
public class ItemOrdemEmbutido {

    private String catalogoItemId;

    private Integer catalogoItemIdSql;

    private String codigo;

    @NotBlank(message = "O nome do item da ordem de servico e obrigatorio.")
    private String nome;

    @NotNull(message = "O tipo do item (PECA ou SERVICO) e obrigatorio.")
    private TipoCatalogoItem tipo;

    private String unidadeMedida;

    @NotNull(message = "A quantidade do item e obrigatoria.")
    @DecimalMin(value = "0.01", message = "A quantidade deve ser maior que zero.")
    private BigDecimal quantidade;

    @NotNull(message = "O valor unitario do item e obrigatorio.")
    @DecimalMin(value = "0.0", message = "O valor unitario nao pode ser negativo.")
    private BigDecimal valorUnitario;

    @DecimalMin(value = "0.0", message = "O desconto nao pode ser negativo.")
    private BigDecimal desconto;

    private BigDecimal subtotal;

    /**
     * Construtor padrao para desserializacao JSON/XML e Spring Data MongoDB.
     */
    public ItemOrdemEmbutido() {
        this.desconto = BigDecimal.ZERO;
        this.subtotal = BigDecimal.ZERO;
    }

    /**
     * Cria um item embutido de ordem de servico calculando automaticamente o subtotal.
     *
     * @param catalogoItemId    ObjectId opcional do item na colecao {@code catalogo_itens}
     * @param catalogoItemIdSql ID SQLite opcional do item de catalogo
     * @param codigo            codigo unico do item no catalogo
     * @param nome              nome descritivo da peca ou servico
     * @param tipo              classificacao ({@link TipoCatalogoItem#PECA} ou {@link TipoCatalogoItem#SERVICO})
     * @param unidadeMedida     unidade de medida (ex.: {@code UN}, {@code HR})
     * @param quantidade        quantidade aplicada
     * @param valorUnitario     valor unitario em reais
     * @param desconto          desconto absoluto em reais
     */
    public ItemOrdemEmbutido(
            String catalogoItemId,
            Integer catalogoItemIdSql,
            String codigo,
            String nome,
            TipoCatalogoItem tipo,
            String unidadeMedida,
            BigDecimal quantidade,
            BigDecimal valorUnitario,
            BigDecimal desconto) {
        this.catalogoItemId = catalogoItemId;
        this.catalogoItemIdSql = catalogoItemIdSql;
        this.codigo = codigo;
        this.nome = nome;
        this.tipo = tipo != null ? tipo : TipoCatalogoItem.PECA;
        this.unidadeMedida = unidadeMedida != null && !unidadeMedida.isBlank() ? unidadeMedida : "UN";
        this.quantidade = quantidade != null ? quantidade : BigDecimal.ONE;
        this.valorUnitario = valorUnitario != null ? valorUnitario : BigDecimal.ZERO;
        this.desconto = desconto != null ? desconto : BigDecimal.ZERO;
        recalcularSubtotal();
    }

    /**
     * Recalcula o subtotal liquido ({@code max(0, quantidade * valorUnitario - desconto)}) com 2 casas decimais.
     *
     * @return subtotal recalculado em {@link BigDecimal}
     */
    public BigDecimal recalcularSubtotal() {
        BigDecimal qtd = this.quantidade != null ? this.quantidade : BigDecimal.ZERO;
        BigDecimal unit = this.valorUnitario != null ? this.valorUnitario : BigDecimal.ZERO;
        BigDecimal desc = this.desconto != null ? this.desconto : BigDecimal.ZERO;
        BigDecimal liquido = qtd.multiply(unit).subtract(desc);
        if (liquido.compareTo(BigDecimal.ZERO) < 0) {
            liquido = BigDecimal.ZERO;
        }
        this.subtotal = liquido.setScale(2, RoundingMode.HALF_UP);
        return this.subtotal;
    }

    /**
     * Produz uma copia defensiva independente deste item para gravacao em snapshots imutaveis.
     *
     * @return copia profunda do item
     */
    public ItemOrdemEmbutido copiar() {
        ItemOrdemEmbutido copia = new ItemOrdemEmbutido(
                this.catalogoItemId,
                this.catalogoItemIdSql,
                this.codigo,
                this.nome,
                this.tipo,
                this.unidadeMedida,
                this.quantidade,
                this.valorUnitario,
                this.desconto);
        copia.recalcularSubtotal();
        return copia;
    }

    /** @return ObjectId do item de catalogo */
    public String getCatalogoItemId() {
        return catalogoItemId;
    }

    /** @param catalogoItemId ObjectId do item de catalogo */
    public void setCatalogoItemId(String catalogoItemId) {
        this.catalogoItemId = catalogoItemId;
    }

    /** @return ID SQLite do item de catalogo */
    public Integer getCatalogoItemIdSql() {
        return catalogoItemIdSql;
    }

    /** @param catalogoItemIdSql ID SQLite do item de catalogo */
    public void setCatalogoItemIdSql(Integer catalogoItemIdSql) {
        this.catalogoItemIdSql = catalogoItemIdSql;
    }

    /** @return codigo do item */
    public String getCodigo() {
        return codigo;
    }

    /** @param codigo codigo do item */
    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    /** @return nome do item */
    public String getNome() {
        return nome;
    }

    /** @param nome nome do item */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /** @return tipo do item ({@code PECA} ou {@code SERVICO}) */
    public TipoCatalogoItem getTipo() {
        return tipo;
    }

    /** @param tipo tipo do item */
    public void setTipo(TipoCatalogoItem tipo) {
        this.tipo = tipo;
    }

    /** @return unidade de medida */
    public String getUnidadeMedida() {
        return unidadeMedida;
    }

    /** @param unidadeMedida unidade de medida */
    public void setUnidadeMedida(String unidadeMedida) {
        this.unidadeMedida = unidadeMedida;
    }

    /** @return quantidade aplicada */
    public BigDecimal getQuantidade() {
        return quantidade;
    }

    /** @param quantidade quantidade aplicada */
    public void setQuantidade(BigDecimal quantidade) {
        this.quantidade = quantidade;
    }

    /** @return valor unitario em reais */
    public BigDecimal getValorUnitario() {
        return valorUnitario;
    }

    /** @param valorUnitario valor unitario em reais */
    public void setValorUnitario(BigDecimal valorUnitario) {
        this.valorUnitario = valorUnitario;
    }

    /** @return desconto em reais */
    public BigDecimal getDesconto() {
        return desconto;
    }

    /** @param desconto desconto em reais */
    public void setDesconto(BigDecimal desconto) {
        this.desconto = desconto;
    }

    /** @return subtotal calculado em reais */
    public BigDecimal getSubtotal() {
        return subtotal;
    }

    /** @param subtotal subtotal calculado em reais */
    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof ItemOrdemEmbutido that)) {
            return false;
        }
        return Objects.equals(catalogoItemId, that.catalogoItemId)
                && Objects.equals(codigo, that.codigo)
                && Objects.equals(nome, that.nome)
                && tipo == that.tipo
                && compararDecimal(quantidade, that.quantidade)
                && compararDecimal(valorUnitario, that.valorUnitario)
                && compararDecimal(desconto, that.desconto)
                && compararDecimal(subtotal, that.subtotal);
    }

    @Override
    public int hashCode() {
        return Objects.hash(catalogoItemId, codigo, nome, tipo);
    }

    private boolean compararDecimal(BigDecimal a, BigDecimal b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.compareTo(b) == 0;
    }
}
