package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.Instant;
import java.util.Objects;

/**
 * Entidade relacional que representa um ativo (equipamento, veiculo ou sistema) vinculado
 * em relacionamento 1:N a um {@link Cliente} no banco SQLite.
 */
@DatabaseTable(tableName = "ativos")
public class Ativo {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, columnName = "cliente_id")
    private Cliente cliente;

    @DatabaseField(canBeNull = false, dataType = DataType.ENUM_STRING)
    private CategoriaAtivo categoria;

    @DatabaseField(columnName = "identificador_unico", canBeNull = false, unique = true)
    private String identificadorUnico;

    @DatabaseField(canBeNull = false)
    private String marca;

    @DatabaseField(canBeNull = false)
    private String modelo;

    @DatabaseField(columnName = "descricao_resumida")
    private String descricaoResumida;

    @DatabaseField(columnName = "criado_em", canBeNull = false)
    private String criadoEm;

    /**
     * Construtor sem argumentos exigido pelo ORMLite.
     */
    public Ativo() {
        this.criadoEm = Instant.now().toString();
    }

    /**
     * Cria uma nova instancia de ativo associada a um cliente e categoria.
     *
     * @param cliente            cliente proprietario do ativo (lado 1 da relacao 1:N)
     * @param categoria          categoria de classificacao do ativo
     * @param identificadorUnico numero de serie, placa ou codigo patrimonial unico
     * @param marca              fabricante ou marca do ativo
     * @param modelo             modelo comercial ou tecnico do ativo
     * @param descricaoResumida  resumo descritivo opcional do ativo
     */
    public Ativo(
            Cliente cliente,
            CategoriaAtivo categoria,
            String identificadorUnico,
            String marca,
            String modelo,
            String descricaoResumida) {
        this.cliente = cliente;
        this.categoria = categoria;
        this.identificadorUnico = identificadorUnico;
        this.marca = marca;
        this.modelo = modelo;
        this.descricaoResumida = descricaoResumida;
        this.criadoEm = Instant.now().toString();
    }

    /**
     * Retorna o identificador numerico gerado pelo SQLite.
     *
     * @return identificador do ativo
     */
    public Integer getId() {
        return id;
    }

    /**
     * Define o identificador numerico do ativo.
     *
     * @param id identificador do ativo
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * Retorna o cliente proprietario vinculado ao ativo.
     *
     * @return instancia de {@link Cliente} proprietaria
     */
    public Cliente getCliente() {
        return cliente;
    }

    /**
     * Define o cliente proprietario do ativo.
     *
     * @param cliente instancia de {@link Cliente} proprietaria
     */
    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    /**
     * Retorna a categoria de classificacao do ativo.
     *
     * @return categoria do ativo
     */
    public CategoriaAtivo getCategoria() {
        return categoria;
    }

    /**
     * Define a categoria de classificacao do ativo.
     *
     * @param categoria categoria do ativo
     */
    public void setCategoria(CategoriaAtivo categoria) {
        this.categoria = categoria;
    }

    /**
     * Retorna o identificador unico do ativo (serial, placa ou codigo patrimonial).
     *
     * @return identificador unico
     */
    public String getIdentificadorUnico() {
        return identificadorUnico;
    }

    /**
     * Define o identificador unico do ativo.
     *
     * @param identificadorUnico numero de serie, placa ou patrimonio
     */
    public void setIdentificadorUnico(String identificadorUnico) {
        this.identificadorUnico = identificadorUnico;
    }

    /**
     * Retorna a marca ou fabricante do ativo.
     *
     * @return marca do ativo
     */
    public String getMarca() {
        return marca;
    }

    /**
     * Define a marca ou fabricante do ativo.
     *
     * @param marca marca do ativo
     */
    public void setMarca(String marca) {
        this.marca = marca;
    }

    /**
     * Retorna o modelo do ativo.
     *
     * @return modelo do ativo
     */
    public String getModelo() {
        return modelo;
    }

    /**
     * Define o modelo do ativo.
     *
     * @param modelo modelo do ativo
     */
    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    /**
     * Retorna a descricao resumida do ativo.
     *
     * @return descricao resumida
     */
    public String getDescricaoResumida() {
        return descricaoResumida;
    }

    /**
     * Define a descricao resumida do ativo.
     *
     * @param descricaoResumida texto descritivo resumido
     */
    public void setDescricaoResumida(String descricaoResumida) {
        this.descricaoResumida = descricaoResumida;
    }

    /**
     * Retorna o instante de criacao no formato ISO-8601.
     *
     * @return data/hora de criacao em ISO-8601
     */
    public String getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de criacao no formato ISO-8601.
     *
     * @param criadoEm data/hora de criacao em ISO-8601
     */
    public void setCriadoEm(String criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Ativo ativo)) {
            return false;
        }
        return Objects.equals(id, ativo.id) && Objects.equals(identificadorUnico, ativo.identificadorUnico);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, identificadorUnico);
    }

    @Override
    public String toString() {
        return "Ativo{id=" + id + ", categoria=" + categoria + ", identificadorUnico='" + identificadorUnico + "'}";
    }
}
