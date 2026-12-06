package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.TypeAlias;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Objects;

/**
 * Documento MongoDB (ODM) que representa um cliente na colecao {@code clientes}.
 */
@Document(collection = "clientes")
@TypeAlias("cliente")
public class ClienteDocumento {

    @Id
    private String id;

    private Integer idSql;

    private String nome;

    @Indexed(unique = true)
    private String documento;

    private String telefone;

    private String email;

    private String endereco;

    private Instant criadoEm;

    private Instant atualizadoEm;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB.
     */
    public ClienteDocumento() {
    }

    /**
     * Cria um documento de cliente com os campos principais preenchidos.
     *
     * @param nome      nome completo ou razao social
     * @param documento CPF ou CNPJ unico
     * @param telefone  telefone de contato
     * @param email     endereco de e-mail
     * @param endereco  endereco completo
     */
    public ClienteDocumento(String nome, String documento, String telefone, String email, String endereco) {
        this.nome = nome;
        this.documento = documento;
        this.telefone = telefone;
        this.email = email;
        this.endereco = endereco;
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
     * Retorna o nome do cliente.
     *
     * @return nome completo ou razao social
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome do cliente.
     *
     * @param nome nome completo ou razao social
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Retorna o documento unico (CPF ou CNPJ) do cliente.
     *
     * @return CPF ou CNPJ
     */
    public String getDocumento() {
        return documento;
    }

    /**
     * Define o documento unico (CPF ou CNPJ) do cliente.
     *
     * @param documento CPF ou CNPJ
     */
    public void setDocumento(String documento) {
        this.documento = documento;
    }

    /**
     * Retorna o telefone do cliente.
     *
     * @return telefone de contato
     */
    public String getTelefone() {
        return telefone;
    }

    /**
     * Define o telefone do cliente.
     *
     * @param telefone telefone de contato
     */
    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    /**
     * Retorna o e-mail do cliente.
     *
     * @return e-mail de contato
     */
    public String getEmail() {
        return email;
    }

    /**
     * Define o e-mail do cliente.
     *
     * @param email e-mail de contato
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * Retorna o endereco do cliente.
     *
     * @return endereco cadastrado
     */
    public String getEndereco() {
        return endereco;
    }

    /**
     * Define o endereco do cliente.
     *
     * @param endereco endereco cadastrado
     */
    public void setEndereco(String endereco) {
        this.endereco = endereco;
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
        if (!(outro instanceof ClienteDocumento that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(documento, that.documento);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, documento);
    }
}
