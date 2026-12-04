package br.ufg.inf.ordemsync.integrador.evento;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

/**
 * Envelope de mensagem publicado nos canais Pub/Sub do Redis para sincronizacao de eventos CRUD
 * entre o ambiente relacional (SQLite) e o ambiente documental (MongoDB).
 */
public class EventoCrud {

    /** Origem identificando eventos produzidos pelo aplicativo desktop (SQLite). */
    public static final String ORIGEM_DESKTOP = "DESKTOP_SQLITE";

    /** Origem identificando eventos produzidos pela API REST (MongoDB). */
    public static final String ORIGEM_API = "API_MONGODB";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private String idEvento;
    private String origem;
    private String entidade;
    private String operacao;
    private Integer idSql;
    private String idMongo;
    private String hashConteudo;
    private String ocorridoEm;
    private String payloadJson;

    /**
     * Construtor padrao para desserializacao JSON.
     */
    public EventoCrud() {
    }

    /**
     * Cria um novo envelope de evento CRUD preenchido com UUID e carimbo de data/hora atual.
     *
     * @param origem       identificador do produtor ({@link #ORIGEM_DESKTOP} ou {@link #ORIGEM_API})
     * @param entidade     nome logico da entidade (ex.: {@code CLIENTE})
     * @param operacao     operacao CRUD ({@code CRIACAO}, {@code ATUALIZACAO} ou {@code EXCLUSAO})
     * @param idSql        chave primaria no SQLite, quando conhecida
     * @param idMongo      identificador no MongoDB, quando conhecido
     * @param hashConteudo hash SHA-256 do modelo canonico para prevencao de loops
     * @param payloadJson  conteudo serializado do modelo canonico
     * @return nova instancia de {@link EventoCrud}
     */
    public static EventoCrud criar(
            String origem,
            String entidade,
            String operacao,
            Integer idSql,
            String idMongo,
            String hashConteudo,
            String payloadJson) {
        EventoCrud evento = new EventoCrud();
        evento.setIdEvento(UUID.randomUUID().toString());
        evento.setOrigem(origem);
        evento.setEntidade(entidade);
        evento.setOperacao(operacao);
        evento.setIdSql(idSql);
        evento.setIdMongo(idMongo);
        evento.setHashConteudo(hashConteudo);
        evento.setOcorridoEm(Instant.now().toString());
        evento.setPayloadJson(payloadJson);
        return evento;
    }

    /**
     * Serializa este evento para uma string JSON.
     *
     * @return representacao JSON do evento
     */
    public String paraJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar EventoCrud para JSON", e);
        }
    }

    /**
     * Desserializa um JSON recebido do canal Pub/Sub em uma instancia de {@link EventoCrud}.
     *
     * @param json texto JSON da mensagem
     * @return instancia desserializada
     */
    public static EventoCrud deJson(String json) {
        try {
            return MAPPER.readValue(json, EventoCrud.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON de EventoCrud invalido", e);
        }
    }

    /**
     * Retorna o UUID unico deste evento.
     *
     * @return identificador do evento
     */
    public String getIdEvento() {
        return idEvento;
    }

    /**
     * Define o UUID unico deste evento.
     *
     * @param idEvento identificador do evento
     */
    public void setIdEvento(String idEvento) {
        this.idEvento = idEvento;
    }

    /**
     * Retorna a origem produtora do evento.
     *
     * @return origem do evento
     */
    public String getOrigem() {
        return origem;
    }

    /**
     * Define a origem produtora do evento.
     *
     * @param origem origem do evento
     */
    public void setOrigem(String origem) {
        this.origem = origem;
    }

    /**
     * Retorna o nome logico da entidade afetada.
     *
     * @return entidade do dominio
     */
    public String getEntidade() {
        return entidade;
    }

    /**
     * Define o nome logico da entidade afetada.
     *
     * @param entidade entidade do dominio
     */
    public void setEntidade(String entidade) {
        this.entidade = entidade;
    }

    /**
     * Retorna a operacao executada ({@code CRIACAO}, {@code ATUALIZACAO}, {@code EXCLUSAO}).
     *
     * @return operacao CRUD
     */
    public String getOperacao() {
        return operacao;
    }

    /**
     * Define a operacao executada.
     *
     * @param operacao operacao CRUD
     */
    public void setOperacao(String operacao) {
        this.operacao = operacao;
    }

    /**
     * Retorna o identificador numerico no SQLite.
     *
     * @return ID no SQLite ou {@code null}
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o identificador numerico no SQLite.
     *
     * @param idSql ID no SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o identificador do documento no MongoDB.
     *
     * @return ID no MongoDB ou {@code null}
     */
    public String getIdMongo() {
        return idMongo;
    }

    /**
     * Define o identificador do documento no MongoDB.
     *
     * @param idMongo ID no MongoDB
     */
    public void setIdMongo(String idMongo) {
        this.idMongo = idMongo;
    }

    /**
     * Retorna o hash SHA-256 do conteudo canonico utilizado para evitar loops infinitos.
     *
     * @return hash hexadecimal SHA-256
     */
    public String getHashConteudo() {
        return hashConteudo;
    }

    /**
     * Define o hash SHA-256 do conteudo canonico.
     *
     * @param hashConteudo hash hexadecimal SHA-256
     */
    public void setHashConteudo(String hashConteudo) {
        this.hashConteudo = hashConteudo;
    }

    /**
     * Retorna o instante de geracao do evento em ISO-8601.
     *
     * @return data/hora em texto ISO-8601
     */
    public String getOcorridoEm() {
        return ocorridoEm;
    }

    /**
     * Define o instante de geracao do evento em ISO-8601.
     *
     * @param ocorridoEm data/hora em texto ISO-8601
     */
    public void setOcorridoEm(String ocorridoEm) {
        this.ocorridoEm = ocorridoEm;
    }

    /**
     * Retorna o JSON do objeto canonico transportado.
     *
     * @return payload JSON
     */
    public String getPayloadJson() {
        return payloadJson;
    }

    /**
     * Define o JSON do objeto canonico transportado.
     *
     * @param payloadJson payload JSON
     */
    public void setPayloadJson(String payloadJson) {
        this.payloadJson = payloadJson;
    }
}
