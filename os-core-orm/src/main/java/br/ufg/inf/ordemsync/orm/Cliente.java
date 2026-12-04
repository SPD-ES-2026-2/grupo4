package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.Instant;
import java.util.Objects;

/**
 * Entidade relacional que representa um cliente atendido pela assistencia tecnica no SQLite.
 */
@DatabaseTable(tableName = "clientes")
public class Cliente {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false)
    private String nome;

    @DatabaseField(canBeNull = false, unique = true)
    private String documento;

    @DatabaseField
    private String telefone;

    @DatabaseField
    private String email;

    @DatabaseField
    private String endereco;

    @DatabaseField(columnName = "criado_em", canBeNull = false)
    private String criadoEm;

    /**
     * Construtor sem argumentos exigido pelo ORMLite.
     */
    public Cliente() {
        this.criadoEm = Instant.now().toString();
    }

    /**
     * Cria uma nova instancia de cliente com os dados principais preenchidos.
     *
     * @param nome      nome completo ou razao social do cliente
     * @param documento CPF ou CNPJ unico do cliente
     * @param telefone  telefone de contato
     * @param email     endereco de e-mail
     * @param endereco  endereco residencial ou comercial
     */
    public Cliente(String nome, String documento, String telefone, String email, String endereco) {
        this.nome = nome;
        this.documento = documento;
        this.telefone = telefone;
        this.email = email;
        this.endereco = endereco;
        this.criadoEm = Instant.now().toString();
    }

    /**
     * Retorna o identificador numerico gerado pelo SQLite.
     *
     * @return identificador do cliente
     */
    public Integer getId() {
        return id;
    }

    /**
     * Define o identificador numerico do cliente.
     *
     * @param id identificador do cliente
     */
    public void setId(Integer id) {
        this.id = id;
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
     * Retorna o documento (CPF ou CNPJ) do cliente.
     *
     * @return documento unico
     */
    public String getDocumento() {
        return documento;
    }

    /**
     * Define o documento (CPF ou CNPJ) do cliente.
     *
     * @param documento documento unico
     */
    public void setDocumento(String documento) {
        this.documento = documento;
    }

    /**
     * Retorna o telefone de contato do cliente.
     *
     * @return telefone informado
     */
    public String getTelefone() {
        return telefone;
    }

    /**
     * Define o telefone de contato do cliente.
     *
     * @param telefone telefone de contato
     */
    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    /**
     * Retorna o endereco de e-mail do cliente.
     *
     * @return e-mail informado
     */
    public String getEmail() {
        return email;
    }

    /**
     * Define o endereco de e-mail do cliente.
     *
     * @param email e-mail de contato
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * Retorna o endereco fisico do cliente.
     *
     * @return endereco cadastrado
     */
    public String getEndereco() {
        return endereco;
    }

    /**
     * Define o endereco fisico do cliente.
     *
     * @param endereco endereco do cliente
     */
    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    /**
     * Retorna o carimbo de data/hora de criacao no formato ISO-8601.
     *
     * @return instante de criacao em texto ISO-8601
     */
    public String getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o carimbo de data/hora de criacao no formato ISO-8601.
     *
     * @param criadoEm instante de criacao em texto ISO-8601
     */
    public void setCriadoEm(String criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Cliente cliente)) {
            return false;
        }
        return Objects.equals(id, cliente.id) && Objects.equals(documento, cliente.documento);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, documento);
    }

    @Override
    public String toString() {
        return "Cliente{id=" + id + ", nome='" + nome + "', documento='" + documento + "'}";
    }
}
