package br.ufg.inf.ordemsync.integrador.canonico;

import br.ufg.inf.ordemsync.integrador.sincronizacao.AntiLoopHashService;
import br.ufg.inf.ordemsync.orm.CatalogoItem;
import br.ufg.inf.ordemsync.orm.TipoCatalogoItem;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Locale;
import java.util.Objects;

/**
 * Modelo de Dados Canonico para a entidade CatalogoItem (pecas e servicos),
 * desacoplando o esquema SQLite (ORMLite) do documento MongoDB ({@code catalogo_itens})
 * durante a sincronizacao via Redis Pub/Sub.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CatalogoCanonico {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final AntiLoopHashService HASH_SERVICE = new AntiLoopHashService();

    private Integer idSql;
    private String idMongo;
    private String codigo;
    private String nome;
    private String tipo;
    private String unidadeMedida;
    private Double valorUnitarioPadrao;
    private Integer estoqueAtual;
    private String criadoEm;

    /**
     * Construtor padrao para desserializacao JSON.
     */
    public CatalogoCanonico() {
        this.tipo = TipoCatalogoItem.PECA.name();
        this.unidadeMedida = "UN";
        this.valorUnitarioPadrao = 0.0;
        this.estoqueAtual = 0;
    }

    /**
     * Cria uma instancia completa de item de catalogo canonico.
     *
     * @param idSql               identificador no SQLite
     * @param idMongo             ObjectId no MongoDB
     * @param codigo              codigo unico do item
     * @param nome                nome descritivo
     * @param tipo                tipo ({@code PECA} ou {@code SERVICO})
     * @param unidadeMedida       unidade comercial ({@code UN}, {@code HR}, etc.)
     * @param valorUnitarioPadrao valor unitario padrao em reais
     * @param estoqueAtual        saldo atual em estoque
     * @param criadoEm            instante de criacao em ISO-8601
     */
    public CatalogoCanonico(
            Integer idSql,
            String idMongo,
            String codigo,
            String nome,
            String tipo,
            String unidadeMedida,
            Double valorUnitarioPadrao,
            Integer estoqueAtual,
            String criadoEm) {
        this.idSql = idSql;
        this.idMongo = idMongo;
        this.codigo = codigo;
        this.nome = nome;
        this.tipo = tipo != null ? tipo : TipoCatalogoItem.PECA.name();
        this.unidadeMedida = unidadeMedida != null ? unidadeMedida : "UN";
        this.valorUnitarioPadrao = valorUnitarioPadrao != null ? valorUnitarioPadrao : 0.0;
        this.estoqueAtual = estoqueAtual != null ? estoqueAtual : 0;
        this.criadoEm = criadoEm;
    }

    /**
     * Converte uma entidade relacional {@link CatalogoItem} do SQLite para o formato canonico.
     *
     * @param item    entidade SQLite
     * @param idMongo ObjectId correlacionado no MongoDB, quando conhecido
     * @return instancia de {@link CatalogoCanonico}
     */
    public static CatalogoCanonico deCatalogoSql(CatalogoItem item, String idMongo) {
        return new CatalogoCanonico(
                item.getId(),
                idMongo,
                item.getCodigo(),
                item.getNome(),
                item.getTipo() != null ? item.getTipo().name() : TipoCatalogoItem.PECA.name(),
                item.getUnidadeMedida(),
                item.getValorUnitarioPadrao(),
                item.getEstoqueAtual(),
                item.getCriadoEm());
    }

    /**
     * Converte este modelo canonico em uma entidade {@link CatalogoItem} pronta para o SQLite.
     *
     * @return entidade {@link CatalogoItem} preenchida
     */
    public CatalogoItem paraCatalogoSql() {
        TipoCatalogoItem tipoEnum;
        try {
            tipoEnum = tipo != null && !tipo.isBlank()
                    ? TipoCatalogoItem.valueOf(tipo.trim().toUpperCase(Locale.ROOT))
                    : TipoCatalogoItem.PECA;
        } catch (IllegalArgumentException e) {
            tipoEnum = TipoCatalogoItem.PECA;
        }
        CatalogoItem item = new CatalogoItem(
                codigo,
                nome,
                tipoEnum,
                unidadeMedida != null && !unidadeMedida.isBlank() ? unidadeMedida : "UN",
                valorUnitarioPadrao != null ? valorUnitarioPadrao : 0.0,
                estoqueAtual != null ? estoqueAtual : 0);
        item.setId(idSql);
        if (criadoEm != null && !criadoEm.isBlank()) {
            item.setCriadoEm(criadoEm);
        }
        return item;
    }

    /**
     * Calcula o hash SHA-256 deterministico dos atributos de negocio para bloqueio anti-loop.
     *
     * @return resumo SHA-256 em hexadecimal minusculo
     */
    public String calcularHashSha256() {
        String valorFormatado = valorUnitarioPadrao != null
                ? String.format(Locale.ROOT, "%.2f", valorUnitarioPadrao)
                : "0.00";
        return HASH_SERVICE.calcularHashCampos(
                codigo != null ? codigo.trim().toUpperCase(Locale.ROOT) : "",
                nome,
                tipo != null ? tipo.trim().toUpperCase(Locale.ROOT) : "",
                unidadeMedida != null ? unidadeMedida.trim().toUpperCase(Locale.ROOT) : "",
                valorFormatado,
                String.valueOf(estoqueAtual != null ? estoqueAtual : 0));
    }

    /**
     * Serializa este objeto canonico em JSON.
     *
     * @return string JSON
     */
    public String paraJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar CatalogoCanonico para JSON", e);
        }
    }

    /**
     * Desserializa um texto JSON em {@link CatalogoCanonico}.
     *
     * @param json texto JSON
     * @return instancia desserializada
     */
    public static CatalogoCanonico deJson(String json) {
        try {
            return MAPPER.readValue(json, CatalogoCanonico.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON de CatalogoCanonico invalido", e);
        }
    }

    /** @return ID numerico no SQLite */
    public Integer getIdSql() {
        return idSql;
    }

    /** @param idSql ID numerico no SQLite */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /** @return ObjectId no MongoDB */
    public String getIdMongo() {
        return idMongo;
    }

    /** @param idMongo ObjectId no MongoDB */
    public void setIdMongo(String idMongo) {
        this.idMongo = idMongo;
    }

    /** @return codigo unico do item */
    public String getCodigo() {
        return codigo;
    }

    /** @param codigo codigo unico do item */
    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    /** @return nome descritivo */
    public String getNome() {
        return nome;
    }

    /** @param nome nome descritivo */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /** @return tipo ({@code PECA} ou {@code SERVICO}) */
    public String getTipo() {
        return tipo;
    }

    /** @param tipo tipo ({@code PECA} ou {@code SERVICO}) */
    public void setTipo(String tipo) {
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
    public Double getValorUnitarioPadrao() {
        return valorUnitarioPadrao;
    }

    /** @param valorUnitarioPadrao valor unitario padrao em reais */
    public void setValorUnitarioPadrao(Double valorUnitarioPadrao) {
        this.valorUnitarioPadrao = valorUnitarioPadrao;
    }

    /** @return estoque atual */
    public Integer getEstoqueAtual() {
        return estoqueAtual;
    }

    /** @param estoqueAtual estoque atual */
    public void setEstoqueAtual(Integer estoqueAtual) {
        this.estoqueAtual = estoqueAtual;
    }

    /** @return instante de criacao ISO-8601 */
    public String getCriadoEm() {
        return criadoEm;
    }

    /** @param criadoEm instante de criacao ISO-8601 */
    public void setCriadoEm(String criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof CatalogoCanonico that)) {
            return false;
        }
        return Objects.equals(idSql, that.idSql)
                && Objects.equals(idMongo, that.idMongo)
                && Objects.equals(codigo, that.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idSql, idMongo, codigo);
    }
}
