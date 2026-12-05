package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.TypeAlias;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Documento ODM da colecao {@code catalogo_itens} no MongoDB representando uma peca ou servico
 * reutilizavel na composicao de orcamentos de ordens de servico.
 */
@Document(collection = "catalogo_itens")
@TypeAlias("catalogo_item")
public class CatalogoItemDocumento {

    @Id
    private String id;

    private Integer idSql;

    @Indexed(unique = true)
    private String codigo;

    private String nome;

    @Indexed
    private TipoCatalogoItem tipo;

    private String unidadeMedida;

    private BigDecimal valorUnitarioPadrao;

    private Integer estoqueAtual;

    private Instant criadoEm;

    private Instant atualizadoEm;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB.
     */
    public CatalogoItemDocumento() {
    }

    /**
     * Cria um documento de item de catalogo preenchido.
     *
     * @param codigo              codigo unico do item (ex.: {@code PEC-001})
     * @param nome                nome descritivo da peca ou servico
     * @param tipo                tipo do item ({@link TipoCatalogoItem#PECA} ou {@link TipoCatalogoItem#SERVICO})
     * @param unidadeMedida       unidade comercial (ex.: {@code UN}, {@code HR})
     * @param valorUnitarioPadrao valor unitario padrao em reais
     * @param estoqueAtual        saldo em estoque (zero para servicos)
     */
    public CatalogoItemDocumento(
            String codigo,
            String nome,
            TipoCatalogoItem tipo,
            String unidadeMedida,
            BigDecimal valorUnitarioPadrao,
            Integer estoqueAtual) {
        Instant agora = Instant.now();
        this.codigo = codigo;
        this.nome = nome;
        this.tipo = tipo;
        this.unidadeMedida = unidadeMedida;
        this.valorUnitarioPadrao = valorUnitarioPadrao != null ? valorUnitarioPadrao : BigDecimal.ZERO;
        this.estoqueAtual = estoqueAtual != null ? estoqueAtual : 0;
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    /** @return ObjectId no MongoDB */
    public String getId() {
        return id;
    }

    /** @param id ObjectId no MongoDB */
    public void setId(String id) {
        this.id = id;
    }

    /** @return identificador correlacionado no SQLite */
    public Integer getIdSql() {
        return idSql;
    }

    /** @param idSql identificador correlacionado no SQLite */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /** @return codigo unico do item */
    public String getCodigo() {
        return codigo;
    }

    /** @param codigo codigo unico do item */
    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    /** @return nome descritivo da peca ou servico */
    public String getNome() {
        return nome;
    }

    /** @param nome nome descritivo da peca ou servico */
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

    /** @return valor unitario padrao em reais */
    public BigDecimal getValorUnitarioPadrao() {
        return valorUnitarioPadrao;
    }

    /** @param valorUnitarioPadrao valor unitario padrao em reais */
    public void setValorUnitarioPadrao(BigDecimal valorUnitarioPadrao) {
        this.valorUnitarioPadrao = valorUnitarioPadrao;
    }

    /** @return estoque atual disponivel */
    public Integer getEstoqueAtual() {
        return estoqueAtual;
    }

    /** @param estoqueAtual estoque atual disponivel */
    public void setEstoqueAtual(Integer estoqueAtual) {
        this.estoqueAtual = estoqueAtual;
    }

    /** @return instante de criacao em UTC */
    public Instant getCriadoEm() {
        return criadoEm;
    }

    /** @param criadoEm instante de criacao em UTC */
    public void setCriadoEm(Instant criadoEm) {
        this.criadoEm = criadoEm;
    }

    /** @return instante da ultima atualizacao em UTC */
    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    /** @param atualizadoEm instante da ultima atualizacao em UTC */
    public void setAtualizadoEm(Instant atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof CatalogoItemDocumento that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(codigo, that.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, codigo);
    }
}
