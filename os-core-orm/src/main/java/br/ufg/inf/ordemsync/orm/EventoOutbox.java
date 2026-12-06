package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.Instant;
import java.util.Objects;

/**
 * Registro da tabela de outbox local que garante entrega eventual de eventos de sincronizacao
 * gerados pelo aplicativo desktop em modo offline-first.
 */
@DatabaseTable(tableName = "eventos_outbox")
public class EventoOutbox {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false)
    private String entidade;

    @DatabaseField(columnName = "id_entidade", canBeNull = false)
    private Integer idEntidade;

    @DatabaseField(canBeNull = false, dataType = DataType.ENUM_STRING)
    private OperacaoOutbox operacao;

    @DatabaseField(columnName = "payload_json", canBeNull = false)
    private String payloadJson;

    @DatabaseField(columnName = "status_envio", canBeNull = false, dataType = DataType.ENUM_STRING)
    private StatusEnvioOutbox statusEnvio;

    @DatabaseField(canBeNull = false)
    private int tentativas;

    @DatabaseField(columnName = "criado_em", canBeNull = false)
    private String criadoEm;

    /**
     * Construtor sem argumentos exigido pelo ORMLite.
     */
    public EventoOutbox() {
        this.statusEnvio = StatusEnvioOutbox.PENDENTE;
        this.tentativas = 0;
        this.criadoEm = Instant.now().toString();
    }

    /**
     * Cria um novo evento pendente para envio posterior ao barramento de sincronizacao.
     *
     * @param entidade    nome logico da entidade (ex.: {@code CLIENTE})
     * @param idEntidade  identificador numerico da entidade no SQLite
     * @param operacao    operacao realizada sobre a entidade
     * @param payloadJson representacao JSON serializada do estado da entidade
     */
    public EventoOutbox(String entidade, Integer idEntidade, OperacaoOutbox operacao, String payloadJson) {
        this.entidade = entidade;
        this.idEntidade = idEntidade;
        this.operacao = operacao;
        this.payloadJson = payloadJson;
        this.statusEnvio = StatusEnvioOutbox.PENDENTE;
        this.tentativas = 0;
        this.criadoEm = Instant.now().toString();
    }

    /**
     * Retorna o identificador unico do evento.
     *
     * @return identificador do evento
     */
    public Integer getId() {
        return id;
    }

    /**
     * Define o identificador unico do evento.
     *
     * @param id identificador do evento
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * Retorna o nome logico da entidade afetada.
     *
     * @return nome da entidade
     */
    public String getEntidade() {
        return entidade;
    }

    /**
     * Define o nome logico da entidade afetada.
     *
     * @param entidade nome da entidade
     */
    public void setEntidade(String entidade) {
        this.entidade = entidade;
    }

    /**
     * Retorna o identificador da entidade no SQLite.
     *
     * @return chave primaria da entidade
     */
    public Integer getIdEntidade() {
        return idEntidade;
    }

    /**
     * Define o identificador da entidade no SQLite.
     *
     * @param idEntidade chave primaria da entidade
     */
    public void setIdEntidade(Integer idEntidade) {
        this.idEntidade = idEntidade;
    }

    /**
     * Retorna a operacao registrada no evento.
     *
     * @return tipo de operacao
     */
    public OperacaoOutbox getOperacao() {
        return operacao;
    }

    /**
     * Define a operacao registrada no evento.
     *
     * @param operacao tipo de operacao
     */
    public void setOperacao(OperacaoOutbox operacao) {
        this.operacao = operacao;
    }

    /**
     * Retorna o conteudo JSON da entidade no momento do evento.
     *
     * @return payload JSON
     */
    public String getPayloadJson() {
        return payloadJson;
    }

    /**
     * Define o conteudo JSON da entidade no momento do evento.
     *
     * @param payloadJson payload JSON
     */
    public void setPayloadJson(String payloadJson) {
        this.payloadJson = payloadJson;
    }

    /**
     * Retorna o estado atual de envio do evento.
     *
     * @return status de envio
     */
    public StatusEnvioOutbox getStatusEnvio() {
        return statusEnvio;
    }

    /**
     * Define o estado atual de envio do evento.
     *
     * @param statusEnvio status de envio
     */
    public void setStatusEnvio(StatusEnvioOutbox statusEnvio) {
        this.statusEnvio = statusEnvio;
    }

    /**
     * Retorna o numero de tentativas de envio ja realizadas.
     *
     * @return contador de tentativas
     */
    public int getTentativas() {
        return tentativas;
    }

    /**
     * Define o numero de tentativas de envio realizadas.
     *
     * @param tentativas contador de tentativas
     */
    public void setTentativas(int tentativas) {
        this.tentativas = tentativas;
    }

    /**
     * Retorna o instante de criacao do evento no formato ISO-8601.
     *
     * @return data/hora em ISO-8601
     */
    public String getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de criacao do evento no formato ISO-8601.
     *
     * @param criadoEm data/hora em ISO-8601
     */
    public void setCriadoEm(String criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof EventoOutbox evento)) {
            return false;
        }
        return Objects.equals(id, evento.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
