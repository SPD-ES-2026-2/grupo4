package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.Instant;
import java.util.Objects;

/**
 * Entidade relacional que representa uma peca ou servico reutilizavel no catalogo de orcamentos
 * do SQLite. Relaciona-se em cardinalidade N:M com {@link OrdemServico} atraves de {@link ItemOrdemServico}.
 */
@DatabaseTable(tableName = "catalogo_itens")
public class CatalogoItem {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false, unique = true)
    private String codigo;

    @DatabaseField(canBeNull = false)
    private String nome;

    @DatabaseField(canBeNull = false, dataType = DataType.ENUM_STRING)
    private TipoCatalogoItem tipo;

    @DatabaseField(columnName = "unidade_medida", canBeNull = false)
    private String unidadeMedida;

    @DatabaseField(columnName = "valor_unitario_padrao", canBeNull = false)
    private Double valorUnitarioPadrao;

    @DatabaseField(columnName = "estoque_atual", canBeNull = false)
    private Integer estoqueAtual;

    @DatabaseField(columnName = "criado_em", canBeNull = false)
    private String criadoEm;

    /**
     * Construtor sem argumentos exigido pelo ORMLite.
     */
    public CatalogoItem() {
        this.tipo = TipoCatalogoItem.PECA;
        this.unidadeMedida = "UN";
        this.valorUnitarioPadrao = 0.0;
        this.estoqueAtual = 0;
        this.criadoEm = Instant.now().toString();
    }

    /**
     * Cria uma nova instancia de item do catalogo de pecas e servicos.
     *
     * @param codigo              codigo unico do item (ex.: {@code PEC-001}, {@code SRV-010})
     * @param nome                nome descritivo da peca ou servico
     * @param tipo                classificacao {@link TipoCatalogoItem#PECA} ou {@link TipoCatalogoItem#SERVICO}
     * @param unidadeMedida       unidade comercial (ex.: {@code UN}, {@code HR}, {@code KIT})
     * @param valorUnitarioPadrao preco unitario padrao em reais
     * @param estoqueAtual        saldo atual em estoque (zero para servicos sem controle fisico)
     */
    public CatalogoItem(
            String codigo,
            String nome,
            TipoCatalogoItem tipo,
            String unidadeMedida,
            Double valorUnitarioPadrao,
            Integer estoqueAtual) {
        this();
        this.codigo = codigo;
        this.nome = nome;
        this.tipo = tipo != null ? tipo : TipoCatalogoItem.PECA;
        this.unidadeMedida = unidadeMedida != null ? unidadeMedida : "UN";
        this.valorUnitarioPadrao = valorUnitarioPadrao != null ? valorUnitarioPadrao : 0.0;
        this.estoqueAtual = estoqueAtual != null ? estoqueAtual : 0;
    }

    /**
     * Retorna o identificador numerico gerado pelo SQLite.
     *
     * @return identificador do item de catalogo
     */
    public Integer getId() {
        return id;
    }

    /**
     * Define o identificador numerico do item de catalogo.
     *
     * @param id identificador do item
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * Retorna o codigo unico do item no catalogo.
     *
     * @return codigo unico
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Define o codigo unico do item no catalogo.
     *
     * @param codigo codigo unico
     */
    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    /**
     * Retorna o nome descritivo da peca ou servico.
     *
     * @return nome do item
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome descritivo da peca ou servico.
     *
     * @param nome nome do item
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Retorna o tipo do item ({@link TipoCatalogoItem#PECA} ou {@link TipoCatalogoItem#SERVICO}).
     *
     * @return tipo do item
     */
    public TipoCatalogoItem getTipo() {
        return tipo;
    }

    /**
     * Define o tipo do item no catalogo.
     *
     * @param tipo tipo do item
     */
    public void setTipo(TipoCatalogoItem tipo) {
        this.tipo = tipo;
    }

    /**
     * Retorna a unidade de medida comercial (ex.: {@code UN}, {@code HR}, {@code KIT}).
     *
     * @return unidade de medida
     */
    public String getUnidadeMedida() {
        return unidadeMedida;
    }

    /**
     * Define a unidade de medida comercial.
     *
     * @param unidadeMedida unidade de medida
     */
    public void setUnidadeMedida(String unidadeMedida) {
        this.unidadeMedida = unidadeMedida;
    }

    /**
     * Retorna o valor unitario padrao em reais.
     *
     * @return valor unitario padrao
     */
    public Double getValorUnitarioPadrao() {
        return valorUnitarioPadrao;
    }

    /**
     * Define o valor unitario padrao em reais.
     *
     * @param valorUnitarioPadrao valor unitario padrao
     */
    public void setValorUnitarioPadrao(Double valorUnitarioPadrao) {
        this.valorUnitarioPadrao = valorUnitarioPadrao;
    }

    /**
     * Retorna a quantidade atual disponivel em estoque.
     *
     * @return estoque atual
     */
    public Integer getEstoqueAtual() {
        return estoqueAtual;
    }

    /**
     * Define a quantidade atual disponivel em estoque.
     *
     * @param estoqueAtual estoque atual
     */
    public void setEstoqueAtual(Integer estoqueAtual) {
        this.estoqueAtual = estoqueAtual;
    }

    /**
     * Retorna o instante de criacao do item em formato ISO-8601.
     *
     * @return data/hora de criacao
     */
    public String getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de criacao do item em formato ISO-8601.
     *
     * @param criadoEm data/hora de criacao
     */
    public void setCriadoEm(String criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof CatalogoItem that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(codigo, that.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, codigo);
    }

    @Override
    public String toString() {
        return "CatalogoItem{id=" + id + ", codigo='" + codigo + "', nome='" + nome + "', tipo=" + tipo + "}";
    }
}
