package br.ufg.inf.ordemsync.integrador.canonico;

import br.ufg.inf.ordemsync.orm.Cliente;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Modelo de Dados Canonico para a entidade Cliente, desacoplando a representacao SQLite (ORMLite)
 * da representacao documental MongoDB (ODM) durante a sincronizacao via Redis Pub/Sub.
 */
public class ClienteCanonico {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private Integer idSql;
    private String idMongo;
    private String nome;
    private String documento;
    private String telefone;
    private String email;
    private String endereco;
    private String criadoEm;

    /**
     * Construtor padrao para desserializacao JSON.
     */
    public ClienteCanonico() {
    }

    /**
     * Cria um cliente canonico completo.
     *
     * @param idSql     chave primaria no SQLite
     * @param idMongo   identificador do documento no MongoDB
     * @param nome      nome completo ou razao social
     * @param documento CPF ou CNPJ unico
     * @param telefone  telefone de contato
     * @param email     endereco de e-mail
     * @param endereco  endereco completo
     * @param criadoEm  data/hora de criacao em ISO-8601
     */
    public ClienteCanonico(
            Integer idSql,
            String idMongo,
            String nome,
            String documento,
            String telefone,
            String email,
            String endereco,
            String criadoEm) {
        this.idSql = idSql;
        this.idMongo = idMongo;
        this.nome = nome;
        this.documento = documento;
        this.telefone = telefone;
        this.email = email;
        this.endereco = endereco;
        this.criadoEm = criadoEm;
    }

    /**
     * Converte uma entidade relacional {@link Cliente} do SQLite para o modelo canonico.
     *
     * @param cliente entidade SQLite de origem
     * @param idMongo identificador correlacionado no MongoDB, quando ja conhecido
     * @return instancia de {@link ClienteCanonico}
     */
    public static ClienteCanonico deClienteSql(Cliente cliente, String idMongo) {
        return new ClienteCanonico(
                cliente.getId(),
                idMongo,
                cliente.getNome(),
                cliente.getDocumento(),
                cliente.getTelefone(),
                cliente.getEmail(),
                cliente.getEndereco(),
                cliente.getCriadoEm());
    }

    /**
     * Converte este modelo canonico em uma entidade {@link Cliente} pronta para persistencia no SQLite.
     *
     * @return entidade {@link Cliente} preenchida
     */
    public Cliente paraClienteSql() {
        Cliente cliente = new Cliente(nome, documento, telefone, email, endereco);
        cliente.setId(idSql);
        if (criadoEm != null && !criadoEm.isBlank()) {
            cliente.setCriadoEm(criadoEm);
        }
        return cliente;
    }

    /**
     * Calcula o hash SHA-256 deterministico dos atributos de negocio normalizados.
     * Utilizado para deteccao de duplicidade e prevencao de loops infinitos de sincronizacao.
     *
     * @return resumo criptografico SHA-256 em hexadecimal minusculo
     */
    public String calcularHashSha256() {
        String representacao = String.join("|",
                normalizar(nome),
                normalizar(documento),
                normalizar(telefone),
                normalizar(email),
                normalizar(endereco));
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(representacao.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponivel na JVM", e);
        }
    }

    /**
     * Compara o hash atual deste objeto com um hash previamente sincronizado.
     *
     * @param outroHash hash SHA-256 de referencia
     * @return {@code true} se o conteudo de negocio for identico
     */
    public boolean possuiMesmoConteudo(String outroHash) {
        return outroHash != null && calcularHashSha256().equals(outroHash);
    }

    /**
     * Serializa este objeto canonico para JSON.
     *
     * @return string JSON
     */
    public String paraJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar ClienteCanonico para JSON", e);
        }
    }

    /**
     * Desserializa um JSON em {@link ClienteCanonico}.
     *
     * @param json texto JSON
     * @return instancia desserializada
     */
    public static ClienteCanonico deJson(String json) {
        try {
            return MAPPER.readValue(json, ClienteCanonico.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON de ClienteCanonico invalido", e);
        }
    }

    private String normalizar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    /**
     * Retorna o ID numerico no SQLite.
     *
     * @return ID no SQLite
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o ID numerico no SQLite.
     *
     * @param idSql ID no SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o ID do documento no MongoDB.
     *
     * @return ID no MongoDB
     */
    public String getIdMongo() {
        return idMongo;
    }

    /**
     * Define o ID do documento no MongoDB.
     *
     * @param idMongo ID no MongoDB
     */
    public void setIdMongo(String idMongo) {
        this.idMongo = idMongo;
    }

    /**
     * Retorna o nome do cliente.
     *
     * @return nome
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome do cliente.
     *
     * @param nome nome
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Retorna o documento (CPF ou CNPJ).
     *
     * @return documento
     */
    public String getDocumento() {
        return documento;
    }

    /**
     * Define o documento (CPF ou CNPJ).
     *
     * @param documento documento
     */
    public void setDocumento(String documento) {
        this.documento = documento;
    }

    /**
     * Retorna o telefone do cliente.
     *
     * @return telefone
     */
    public String getTelefone() {
        return telefone;
    }

    /**
     * Define o telefone do cliente.
     *
     * @param telefone telefone
     */
    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    /**
     * Retorna o e-mail do cliente.
     *
     * @return e-mail
     */
    public String getEmail() {
        return email;
    }

    /**
     * Define o e-mail do cliente.
     *
     * @param email e-mail
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * Retorna o endereco do cliente.
     *
     * @return endereco
     */
    public String getEndereco() {
        return endereco;
    }

    /**
     * Define o endereco do cliente.
     *
     * @param endereco endereco
     */
    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    /**
     * Retorna o instante de criacao em ISO-8601.
     *
     * @return instante de criacao
     */
    public String getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de criacao em ISO-8601.
     *
     * @param criadoEm instante de criacao
     */
    public void setCriadoEm(String criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof ClienteCanonico that)) {
            return false;
        }
        return Objects.equals(idSql, that.idSql)
                && Objects.equals(idMongo, that.idMongo)
                && Objects.equals(documento, that.documento);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idSql, idMongo, documento);
    }
}
