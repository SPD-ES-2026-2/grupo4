package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.TypeAlias;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Objects;

/**
 * Documento MongoDB (ODM) que representa um ativo na colecao {@code ativos},
 * referenciando seu cliente proprietario e embutindo uma {@link FichaTecnicaBase} polimorfica.
 */
@Document(collection = "ativos")
@TypeAlias("ativo")
public class AtivoDocumento {

    @Id
    private String id;

    private Integer idSql;

    @Indexed
    private String clienteId;

    private Integer clienteIdSql;

    private String categoria;

    @Indexed(unique = true)
    private String identificadorUnico;

    private String marca;

    private String modelo;

    private String descricaoResumida;

    private FichaTecnicaBase fichaTecnica;

    private Instant criadoEm;

    private Instant atualizadoEm;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB.
     */
    public AtivoDocumento() {
    }

    /**
     * Cria um documento de ativo completo com ficha tecnica polimorfica opcional.
     *
     * @param clienteId          identificador do cliente no MongoDB
     * @param categoria          codigo da categoria (ex.: {@code ELETRONICO}, {@code VEICULO} ou customizada)
     * @param identificadorUnico numero de serie, placa ou codigo patrimonial unico
     * @param marca              marca ou fabricante
     * @param modelo             modelo do ativo
     * @param descricaoResumida  descricao resumida opcional
     * @param fichaTecnica       ficha tecnica polimorfica embutida
     */
    public AtivoDocumento(
            String clienteId,
            String categoria,
            String identificadorUnico,
            String marca,
            String modelo,
            String descricaoResumida,
            FichaTecnicaBase fichaTecnica) {
        this.clienteId = clienteId;
        this.categoria = categoria;
        this.identificadorUnico = identificadorUnico;
        this.marca = marca;
        this.modelo = modelo;
        this.descricaoResumida = descricaoResumida;
        this.fichaTecnica = fichaTecnica;
        Instant agora = Instant.now();
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    /**
     * Retorna o ObjectId hexadecimal gerado pelo MongoDB.
     *
     * @return identificador do documento no MongoDB
     */
    public String getId() {
        return id;
    }

    /**
     * Define o identificador do documento no MongoDB.
     *
     * @param id identificador do documento
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Retorna o identificador correlacionado no SQLite quando originado da sincronizacao desktop.
     *
     * @return identificador numerico SQLite ou {@code null}
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o identificador correlacionado no SQLite.
     *
     * @param idSql identificador numerico SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o identificador do cliente proprietario no MongoDB.
     *
     * @return identificador do cliente
     */
    public String getClienteId() {
        return clienteId;
    }

    /**
     * Define o identificador do cliente proprietario no MongoDB.
     *
     * @param clienteId identificador do cliente
     */
    public void setClienteId(String clienteId) {
        this.clienteId = clienteId;
    }

    /**
     * Retorna o identificador numerico do cliente no SQLite, quando correlacionado.
     *
     * @return ID SQLite do cliente ou {@code null}
     */
    public Integer getClienteIdSql() {
        return clienteIdSql;
    }

    /**
     * Define o identificador numerico do cliente no SQLite.
     *
     * @param clienteIdSql ID SQLite do cliente
     */
    public void setClienteIdSql(Integer clienteIdSql) {
        this.clienteIdSql = clienteIdSql;
    }

    /**
     * Retorna o codigo da categoria do ativo.
     *
     * @return codigo da categoria
     */
    public String getCategoria() {
        return categoria;
    }

    /**
     * Define o codigo da categoria do ativo.
     *
     * @param categoria codigo da categoria
     */
    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    /**
     * Retorna o identificador unico do ativo (serial, placa ou patrimonio).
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
     * @param descricaoResumida descricao resumida
     */
    public void setDescricaoResumida(String descricaoResumida) {
        this.descricaoResumida = descricaoResumida;
    }

    /**
     * Retorna a ficha tecnica polimorfica embutida neste documento.
     *
     * @return subclasse concreta de {@link FichaTecnicaBase} ou {@code null}
     */
    public FichaTecnicaBase getFichaTecnica() {
        return fichaTecnica;
    }

    /**
     * Define a ficha tecnica polimorfica embutida neste documento.
     *
     * @param fichaTecnica subclasse concreta de {@link FichaTecnicaBase}
     */
    public void setFichaTecnica(FichaTecnicaBase fichaTecnica) {
        this.fichaTecnica = fichaTecnica;
    }

    /**
     * Retorna o instante de criacao do documento.
     *
     * @return data/hora de criacao em UTC
     */
    public Instant getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de criacao do documento.
     *
     * @param criadoEm data/hora de criacao em UTC
     */
    public void setCriadoEm(Instant criadoEm) {
        this.criadoEm = criadoEm;
    }

    /**
     * Retorna o instante da ultima atualizacao do documento.
     *
     * @return data/hora de atualizacao em UTC
     */
    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * Define o instante da ultima atualizacao do documento.
     *
     * @param atualizadoEm data/hora de atualizacao em UTC
     */
    public void setAtualizadoEm(Instant atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof AtivoDocumento that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(identificadorUnico, that.identificadorUnico);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, identificadorUnico);
    }
}
