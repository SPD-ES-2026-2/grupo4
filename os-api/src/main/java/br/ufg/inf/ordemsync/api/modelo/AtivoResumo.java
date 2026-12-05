package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Objects;

/**
 * Extended Reference embutida em {@link OrdemServicoDocumento} com o resumo do ativo
 * atendido para leitura direta sem consultas secundarias.
 */
public class AtivoResumo {

    @Field("id")
    private String id;
    private Integer idSql;
    private String categoria;
    private String identificadorUnico;
    private String marca;
    private String modelo;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB e Jackson.
     */
    public AtivoResumo() {
    }

    /**
     * Cria uma referencia estendida de ativo.
     *
     * @param id                 identificador do ativo no MongoDB
     * @param idSql              identificador correlacionado no SQLite
     * @param categoria          codigo da categoria do ativo
     * @param identificadorUnico serial, placa ou codigo patrimonial unico
     * @param marca              marca ou fabricante
     * @param modelo             modelo do ativo
     */
    public AtivoResumo(
            String id,
            Integer idSql,
            String categoria,
            String identificadorUnico,
            String marca,
            String modelo) {
        this.id = id;
        this.idSql = idSql;
        this.categoria = categoria;
        this.identificadorUnico = identificadorUnico;
        this.marca = marca;
        this.modelo = modelo;
    }

    /**
     * Constroi um {@link AtivoResumo} a partir de um {@link AtivoDocumento}.
     *
     * @param ativo documento completo do ativo
     * @return resumo embutivel na ordem de servico
     */
    public static AtivoResumo deDocumento(AtivoDocumento ativo) {
        return new AtivoResumo(
                ativo.getId(),
                ativo.getIdSql(),
                ativo.getCategoria(),
                ativo.getIdentificadorUnico(),
                ativo.getMarca(),
                ativo.getModelo());
    }

    /**
     * Retorna o ID do ativo no MongoDB.
     *
     * @return identificador MongoDB
     */
    public String getId() {
        return id;
    }

    /**
     * Define o ID do ativo no MongoDB.
     *
     * @param id identificador MongoDB
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Retorna o ID correlacionado do ativo no SQLite.
     *
     * @return ID SQLite
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o ID correlacionado do ativo no SQLite.
     *
     * @param idSql ID SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o codigo da categoria do ativo.
     *
     * @return categoria
     */
    public String getCategoria() {
        return categoria;
    }

    /**
     * Define o codigo da categoria do ativo.
     *
     * @param categoria categoria
     */
    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    /**
     * Retorna o identificador unico do ativo.
     *
     * @return identificador unico
     */
    public String getIdentificadorUnico() {
        return identificadorUnico;
    }

    /**
     * Define o identificador unico do ativo.
     *
     * @param identificadorUnico identificador unico
     */
    public void setIdentificadorUnico(String identificadorUnico) {
        this.identificadorUnico = identificadorUnico;
    }

    /**
     * Retorna a marca do ativo.
     *
     * @return marca
     */
    public String getMarca() {
        return marca;
    }

    /**
     * Define a marca do ativo.
     *
     * @param marca marca
     */
    public void setMarca(String marca) {
        this.marca = marca;
    }

    /**
     * Retorna o modelo do ativo.
     *
     * @return modelo
     */
    public String getModelo() {
        return modelo;
    }

    /**
     * Define o modelo do ativo.
     *
     * @param modelo modelo
     */
    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof AtivoResumo that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(identificadorUnico, that.identificadorUnico);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, identificadorUnico);
    }
}
