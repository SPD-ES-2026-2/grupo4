package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Objects;

/**
 * Extended Reference embutida em {@link OrdemServicoDocumento} contendo os dados essenciais
 * de exibicao de um cliente para evitar joins repetitivos no painel Kanban.
 */
public class ClienteResumo {

    @Field("id")
    private String id;
    private Integer idSql;
    private String nome;
    private String documento;
    private String telefone;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB e Jackson.
     */
    public ClienteResumo() {
    }

    /**
     * Cria uma referencia estendida de cliente.
     *
     * @param id        identificador do cliente no MongoDB
     * @param idSql     identificador correlacionado no SQLite
     * @param nome      nome ou razao social do cliente
     * @param documento CPF ou CNPJ do cliente
     * @param telefone  telefone principal de contato
     */
    public ClienteResumo(String id, Integer idSql, String nome, String documento, String telefone) {
        this.id = id;
        this.idSql = idSql;
        this.nome = nome;
        this.documento = documento;
        this.telefone = telefone;
    }

    /**
     * Constroi um {@link ClienteResumo} a partir de um {@link ClienteDocumento}.
     *
     * @param cliente documento completo do cliente
     * @return resumo embutivel na ordem de servico
     */
    public static ClienteResumo deDocumento(ClienteDocumento cliente) {
        return new ClienteResumo(
                cliente.getId(),
                cliente.getIdSql(),
                cliente.getNome(),
                cliente.getDocumento(),
                cliente.getTelefone());
    }

    /**
     * Retorna o ID do cliente no MongoDB.
     *
     * @return identificador MongoDB
     */
    public String getId() {
        return id;
    }

    /**
     * Define o ID do cliente no MongoDB.
     *
     * @param id identificador MongoDB
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Retorna o ID correlacionado do cliente no SQLite.
     *
     * @return ID SQLite
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o ID correlacionado do cliente no SQLite.
     *
     * @param idSql ID SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o nome do cliente.
     *
     * @return nome do cliente
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome do cliente.
     *
     * @param nome nome do cliente
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Retorna o CPF ou CNPJ do cliente.
     *
     * @return documento do cliente
     */
    public String getDocumento() {
        return documento;
    }

    /**
     * Define o CPF ou CNPJ do cliente.
     *
     * @param documento documento do cliente
     */
    public void setDocumento(String documento) {
        this.documento = documento;
    }

    /**
     * Retorna o telefone de contato do cliente.
     *
     * @return telefone
     */
    public String getTelefone() {
        return telefone;
    }

    /**
     * Define o telefone de contato do cliente.
     *
     * @param telefone telefone
     */
    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof ClienteResumo that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(documento, that.documento);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, documento);
    }
}
