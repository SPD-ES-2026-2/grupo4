package br.ufg.inf.ordemsync.integrador.mapeamento;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.Instant;
import java.util.Objects;

/**
 * Entidade SQLite que correlaciona chaves primarias entre o banco relacional (SQLite)
 * e o banco documental (MongoDB), armazenando tambem o ultimo hash SHA-256 sincronizado
 * para impedir propagacao em loop.
 */
@DatabaseTable(tableName = "mapeamento_ids")
public class MapeamentoId {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false)
    private String entidade;

    @DatabaseField(columnName = "id_sql")
    private Integer idSql;

    @DatabaseField(columnName = "id_mongo")
    private String idMongo;

    @DatabaseField(columnName = "ultimo_hash")
    private String ultimoHash;

    @DatabaseField(columnName = "atualizado_em", canBeNull = false)
    private String atualizadoEm;

    /**
     * Construtor sem argumentos exigido pelo ORMLite.
     */
    public MapeamentoId() {
        this.atualizadoEm = Instant.now().toString();
    }

    /**
     * Cria um registro de correlacao entre os identificadores SQLite e MongoDB.
     *
     * @param entidade   nome logico da entidade (ex.: {@code CLIENTE})
     * @param idSql      chave primaria numerica no SQLite
     * @param idMongo    ObjectId do documento no MongoDB
     * @param ultimoHash hash SHA-256 do ultimo estado canonico sincronizado
     */
    public MapeamentoId(String entidade, Integer idSql, String idMongo, String ultimoHash) {
        this.entidade = entidade;
        this.idSql = idSql;
        this.idMongo = idMongo;
        this.ultimoHash = ultimoHash;
        this.atualizadoEm = Instant.now().toString();
    }

    /**
     * Retorna o identificador interno da tabela de mapeamento.
     *
     * @return identificador do mapeamento
     */
    public Integer getId() {
        return id;
    }

    /**
     * Define o identificador interno da tabela de mapeamento.
     *
     * @param id identificador do mapeamento
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * Retorna o nome logico da entidade correlacionada.
     *
     * @return nome da entidade
     */
    public String getEntidade() {
        return entidade;
    }

    /**
     * Define o nome logico da entidade correlacionada.
     *
     * @param entidade nome da entidade
     */
    public void setEntidade(String entidade) {
        this.entidade = entidade;
    }

    /**
     * Retorna o identificador no banco SQLite.
     *
     * @return chave primaria SQLite
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o identificador no banco SQLite.
     *
     * @param idSql chave primaria SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o identificador no banco MongoDB.
     *
     * @return ObjectId no MongoDB
     */
    public String getIdMongo() {
        return idMongo;
    }

    /**
     * Define o identificador no banco MongoDB.
     *
     * @param idMongo ObjectId no MongoDB
     */
    public void setIdMongo(String idMongo) {
        this.idMongo = idMongo;
    }

    /**
     * Retorna o ultimo hash SHA-256 sincronizado para esta entidade.
     *
     * @return hash SHA-256 hexadecimal
     */
    public String getUltimoHash() {
        return ultimoHash;
    }

    /**
     * Define o ultimo hash SHA-256 sincronizado.
     *
     * @param ultimoHash hash SHA-256 hexadecimal
     */
    public void setUltimoHash(String ultimoHash) {
        this.ultimoHash = ultimoHash;
    }

    /**
     * Retorna o instante da ultima atualizacao do mapeamento em ISO-8601.
     *
     * @return carimbo de data/hora ISO-8601
     */
    public String getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * Define o instante da ultima atualizacao do mapeamento.
     *
     * @param atualizadoEm carimbo de data/hora ISO-8601
     */
    public void setAtualizadoEm(String atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof MapeamentoId that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
