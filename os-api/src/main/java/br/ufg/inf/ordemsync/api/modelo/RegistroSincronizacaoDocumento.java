package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.TypeAlias;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Objects;

/**
 * Documento ODM de telemetria armazenado na colecao {@code registros_sincronizacao} do MongoDB,
 * registrando cada evento trafegado entre SQLite (ORM) e MongoDB (ODM) via Redis Pub/Sub,
 * incluindo correlacao de IDs, hash anti-loop SHA-256 e latencia em milissegundos.
 */
@Document(collection = "registros_sincronizacao")
@TypeAlias("registro_sincronizacao")
public class RegistroSincronizacaoDocumento {

    @Id
    private String id;

    @Indexed
    private String entidade;

    @Indexed
    private String direcao;

    private Integer idSql;

    private String idMongo;

    private String operacao;

    private String status;

    private String hashConteudo;

    private long latenciaMs;

    private String canalRedis;

    private String detalhes;

    @Indexed
    private Instant registradoEm;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB.
     */
    public RegistroSincronizacaoDocumento() {
    }

    /**
     * Cria um novo registro de telemetria de sincronizacao.
     *
     * @param entidade     nome logico da entidade sincronizada (ex.: {@code ORDEM_SERVICO})
     * @param direcao      direcao da sincronizacao ({@code ORM_PARA_ODM} ou {@code ODM_PARA_ORM})
     * @param idSql        identificador correlacionado no SQLite
     * @param idMongo      ObjectId correlacionado no MongoDB
     * @param operacao     operacao CRUD ({@code CRIACAO}, {@code ATUALIZACAO} ou {@code EXCLUSAO})
     * @param status       resultado ({@code SUCESSO}, {@code BLOQUEADO_ANTILOOP} ou {@code ERRO})
     * @param hashConteudo hash SHA-256 utilizado na protecao anti-loop
     * @param latenciaMs   latencia medida da operacao em milissegundos
     * @param canalRedis   canal Pub/Sub utilizado no transporte
     * @param detalhes     mensagem complementar de diagnostico
     * @param registradoEm instante UTC do registro
     */
    public RegistroSincronizacaoDocumento(
            String entidade,
            String direcao,
            Integer idSql,
            String idMongo,
            String operacao,
            String status,
            String hashConteudo,
            long latenciaMs,
            String canalRedis,
            String detalhes,
            Instant registradoEm) {
        this.entidade = entidade;
        this.direcao = direcao;
        this.idSql = idSql;
        this.idMongo = idMongo;
        this.operacao = operacao;
        this.status = status;
        this.hashConteudo = hashConteudo;
        this.latenciaMs = latenciaMs;
        this.canalRedis = canalRedis;
        this.detalhes = detalhes;
        this.registradoEm = registradoEm;
    }

    /**
     * Retorna o ObjectId hexadecimal no MongoDB.
     *
     * @return identificador do registro
     */
    public String getId() {
        return id;
    }

    /**
     * Define o ObjectId hexadecimal no MongoDB.
     *
     * @param id identificador do registro
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Retorna o nome logico da entidade sincronizada.
     *
     * @return nome da entidade
     */
    public String getEntidade() {
        return entidade;
    }

    /**
     * Define o nome logico da entidade sincronizada.
     *
     * @param entidade nome da entidade
     */
    public void setEntidade(String entidade) {
        this.entidade = entidade;
    }

    /**
     * Retorna a direcao da sincronizacao ({@code ORM_PARA_ODM} ou {@code ODM_PARA_ORM}).
     *
     * @return direcao da sincronizacao
     */
    public String getDirecao() {
        return direcao;
    }

    /**
     * Define a direcao da sincronizacao.
     *
     * @param direcao direcao da sincronizacao
     */
    public void setDirecao(String direcao) {
        this.direcao = direcao;
    }

    /**
     * Retorna a chave primaria correlacionada no SQLite.
     *
     * @return identificador SQLite ou {@code null}
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define a chave primaria correlacionada no SQLite.
     *
     * @param idSql identificador SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o ObjectId correlacionado no MongoDB.
     *
     * @return identificador MongoDB ou {@code null}
     */
    public String getIdMongo() {
        return idMongo;
    }

    /**
     * Define o ObjectId correlacionado no MongoDB.
     *
     * @param idMongo identificador MongoDB
     */
    public void setIdMongo(String idMongo) {
        this.idMongo = idMongo;
    }

    /**
     * Retorna a operacao executada ({@code CRIACAO}, {@code ATUALIZACAO} ou {@code EXCLUSAO}).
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
     * Retorna o status do evento de sincronizacao.
     *
     * @return status da sincronizacao
     */
    public String getStatus() {
        return status;
    }

    /**
     * Define o status do evento de sincronizacao.
     *
     * @param status status da sincronizacao
     */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * Retorna o hash SHA-256 anti-loop do payload sincronizado.
     *
     * @return hash SHA-256 hexadecimal
     */
    public String getHashConteudo() {
        return hashConteudo;
    }

    /**
     * Define o hash SHA-256 anti-loop do payload sincronizado.
     *
     * @param hashConteudo hash SHA-256 hexadecimal
     */
    public void setHashConteudo(String hashConteudo) {
        this.hashConteudo = hashConteudo;
    }

    /**
     * Retorna a latencia medida em milissegundos.
     *
     * @return latencia em ms
     */
    public long getLatenciaMs() {
        return latenciaMs;
    }

    /**
     * Define a latencia medida em milissegundos.
     *
     * @param latenciaMs latencia em ms
     */
    public void setLatenciaMs(long latenciaMs) {
        this.latenciaMs = latenciaMs;
    }

    /**
     * Retorna o canal Redis Pub/Sub utilizado.
     *
     * @return nome do canal Redis
     */
    public String getCanalRedis() {
        return canalRedis;
    }

    /**
     * Define o canal Redis Pub/Sub utilizado.
     *
     * @param canalRedis nome do canal Redis
     */
    public void setCanalRedis(String canalRedis) {
        this.canalRedis = canalRedis;
    }

    /**
     * Retorna observacoes ou detalhes de diagnostico da sincronizacao.
     *
     * @return detalhes textuais
     */
    public String getDetalhes() {
        return detalhes;
    }

    /**
     * Define observacoes ou detalhes de diagnostico da sincronizacao.
     *
     * @param detalhes detalhes textuais
     */
    public void setDetalhes(String detalhes) {
        this.detalhes = detalhes;
    }

    /**
     * Retorna o instante UTC de gravacao do registro de telemetria.
     *
     * @return instante do registro
     */
    public Instant getRegistradoEm() {
        return registradoEm;
    }

    /**
     * Define o instante UTC de gravacao do registro de telemetria.
     *
     * @param registradoEm instante do registro
     */
    public void setRegistradoEm(Instant registradoEm) {
        this.registradoEm = registradoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof RegistroSincronizacaoDocumento that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
