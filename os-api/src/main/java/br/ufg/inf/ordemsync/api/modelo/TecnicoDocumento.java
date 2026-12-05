package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.TypeAlias;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Objects;

/**
 * Documento MongoDB (ODM) que representa um tecnico na colecao {@code tecnicos}.
 */
@Document(collection = "tecnicos")
@TypeAlias("tecnico")
public class TecnicoDocumento {

    @Id
    private String id;

    private Integer idSql;

    private String nome;

    private String especialidade;

    @Indexed(unique = true)
    private String registroProfissional;

    private boolean ativo;

    private Instant criadoEm;

    private Instant atualizadoEm;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB.
     */
    public TecnicoDocumento() {
    }

    /**
     * Cria um documento de tecnico com os dados principais preenchidos.
     *
     * @param nome                 nome completo do tecnico
     * @param especialidade        especialidade tecnica principal
     * @param registroProfissional numero de registro profissional unico
     * @param ativo                indica se o tecnico esta disponivel para novas ordens
     */
    public TecnicoDocumento(String nome, String especialidade, String registroProfissional, boolean ativo) {
        this.nome = nome;
        this.especialidade = especialidade;
        this.registroProfissional = registroProfissional;
        this.ativo = ativo;
        Instant agora = Instant.now();
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    /**
     * Retorna o ObjectId hexadecimal gerado pelo MongoDB.
     *
     * @return identificador do documento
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
     * Retorna o identificador correlacionado no SQLite quando originado do desktop.
     *
     * @return ID SQLite ou {@code null}
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o identificador correlacionado no SQLite.
     *
     * @param idSql ID SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o nome completo do tecnico.
     *
     * @return nome do tecnico
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome completo do tecnico.
     *
     * @param nome nome do tecnico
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
        if (!(outro instanceof TecnicoDocumento that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(registroProfissional, that.registroProfissional);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, registroProfissional);
    }
}
