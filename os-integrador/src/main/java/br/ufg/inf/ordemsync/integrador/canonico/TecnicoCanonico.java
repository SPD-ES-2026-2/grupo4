package br.ufg.inf.ordemsync.integrador.canonico;

import br.ufg.inf.ordemsync.integrador.sincronizacao.AntiLoopHashService;
import br.ufg.inf.ordemsync.orm.Tecnico;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Objects;

/**
 * Modelo de Dados Canonico para a entidade Tecnico, desacoplando a representacao SQLite (ORMLite)
 * da representacao documental MongoDB (ODM) durante a sincronizacao via Redis Pub/Sub.
 */
public class TecnicoCanonico {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final AntiLoopHashService HASH_SERVICE = new AntiLoopHashService();

    private Integer idSql;
    private String idMongo;
    private String nome;
    private String especialidade;
    private String registroProfissional;
    private boolean ativo;
    private String criadoEm;

    /**
     * Construtor padrao para desserializacao JSON.
     */
    public TecnicoCanonico() {
        this.ativo = true;
    }

    /**
     * Cria uma instancia completa de tecnico canonico.
     *
     * @param idSql                chave primaria no SQLite
     * @param idMongo              identificador no MongoDB
     * @param nome                 nome completo do tecnico
     * @param especialidade        especialidade tecnica principal
     * @param registroProfissional registro profissional unico
     * @param ativo                indica se o tecnico esta ativo
     * @param criadoEm             instante de criacao em ISO-8601
     */
    public TecnicoCanonico(
            Integer idSql,
            String idMongo,
            String nome,
            String especialidade,
            String registroProfissional,
            boolean ativo,
            String criadoEm) {
        this.idSql = idSql;
        this.idMongo = idMongo;
        this.nome = nome;
        this.especialidade = especialidade;
        this.registroProfissional = registroProfissional;
        this.ativo = ativo;
        this.criadoEm = criadoEm;
    }

    /**
     * Converte uma entidade relacional {@link Tecnico} do SQLite para o modelo canonico.
     *
     * @param tecnico entidade SQLite de origem
     * @param idMongo identificador correlacionado no MongoDB, quando conhecido
     * @return instancia de {@link TecnicoCanonico}
     */
    public static TecnicoCanonico deTecnicoSql(Tecnico tecnico, String idMongo) {
        return new TecnicoCanonico(
                tecnico.getId(),
                idMongo,
                tecnico.getNome(),
                tecnico.getEspecialidade(),
                tecnico.getRegistroProfissional(),
                tecnico.isAtivo(),
                tecnico.getCriadoEm());
    }

    /**
     * Converte este modelo canonico em uma entidade {@link Tecnico} pronta para o SQLite.
     *
     * @return entidade {@link Tecnico} preenchida
     */
    public Tecnico paraTecnicoSql() {
        Tecnico tecnico = new Tecnico(nome, especialidade, registroProfissional, ativo);
        tecnico.setId(idSql);
        if (criadoEm != null && !criadoEm.isBlank()) {
            tecnico.setCriadoEm(criadoEm);
        }
        return tecnico;
    }

    /**
     * Calcula o hash SHA-256 deterministico dos atributos de negocio normalizados do tecnico.
     *
     * @return resumo criptografico SHA-256 em hexadecimal minusculo
     */
    public String calcularHashSha256() {
        return HASH_SERVICE.calcularHashCampos(
                nome,
                especialidade,
                registroProfissional,
                String.valueOf(ativo));
    }

    /**
     * Compara o hash atual deste objeto com um hash previamente sincronizado.
     *
     * @param outroHash hash SHA-256 de referencia
     * @return {@code true} se o conteudo de negocio for identico
     */
    public boolean possuiMesmoConteudo(String outroHash) {
        return HASH_SERVICE.ehEcoMesmoHash(calcularHashSha256(), outroHash);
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
            throw new IllegalStateException("Falha ao serializar TecnicoCanonico para JSON", e);
        }
    }

    /**
     * Desserializa um texto JSON em {@link TecnicoCanonico}.
     *
     * @param json texto JSON
     * @return instancia desserializada
     */
    public static TecnicoCanonico deJson(String json) {
        try {
            return MAPPER.readValue(json, TecnicoCanonico.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON de TecnicoCanonico invalido", e);
        }
    }

    /**
     * Retorna o ID numerico no SQLite.
     *
     * @return ID SQLite
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o ID numerico no SQLite.
     *
     * @param idSql ID SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o ID do documento no MongoDB.
     *
     * @return ID MongoDB
     */
    public String getIdMongo() {
        return idMongo;
    }

    /**
     * Define o ID do documento no MongoDB.
     *
     * @param idMongo ID MongoDB
     */
    public void setIdMongo(String idMongo) {
        this.idMongo = idMongo;
    }

    /**
     * Retorna o nome completo do tecnico.
     *
     * @return nome
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome completo do tecnico.
     *
     * @param nome nome
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Retorna a especialidade do tecnico.
     *
     * @return especialidade
     */
    public String getEspecialidade() {
        return especialidade;
    }

    /**
     * Define a especialidade do tecnico.
     *
     * @param especialidade especialidade
     */
    public void setEspecialidade(String especialidade) {
        this.especialidade = especialidade;
    }

    /**
     * Retorna o registro profissional unico.
     *
     * @return registro profissional
     */
    public String getRegistroProfissional() {
        return registroProfissional;
    }

    /**
     * Define o registro profissional unico.
     *
     * @param registroProfissional registro profissional
     */
    public void setRegistroProfissional(String registroProfissional) {
        this.registroProfissional = registroProfissional;
    }

    /**
     * Indica se o tecnico esta ativo.
     *
     * @return {@code true} quando ativo
     */
    public boolean isAtivo() {
        return ativo;
    }

    /**
     * Define se o tecnico esta ativo.
     *
     * @param ativo status de disponibilidade
     */
    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    /**
     * Retorna o instante de criacao em ISO-8601.
     *
     * @return data/hora em ISO-8601
     */
    public String getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de criacao em ISO-8601.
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
        if (!(outro instanceof TecnicoCanonico that)) {
            return false;
        }
        return Objects.equals(idSql, that.idSql)
                && Objects.equals(idMongo, that.idMongo)
                && Objects.equals(registroProfissional, that.registroProfissional);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idSql, idMongo, registroProfissional);
    }
}
