package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.Instant;
import java.util.Objects;

/**
 * Entidade relacional que representa um tecnico responsavel pela execucao de servicos no SQLite.
 */
@DatabaseTable(tableName = "tecnicos")
public class Tecnico {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false)
    private String nome;

    @DatabaseField(canBeNull = false)
    private String especialidade;

    @DatabaseField(columnName = "registro_profissional", canBeNull = false, unique = true)
    private String registroProfissional;

    @DatabaseField(canBeNull = false)
    private boolean ativo;

    @DatabaseField(columnName = "criado_em", canBeNull = false)
    private String criadoEm;

    /**
     * Construtor sem argumentos exigido pelo ORMLite.
     */
    public Tecnico() {
        this.ativo = true;
        this.criadoEm = Instant.now().toString();
    }

    /**
     * Cria uma nova instancia de tecnico com os atributos principais preenchidos.
     *
     * @param nome                 nome completo do tecnico
     * @param especialidade        area de atuacao tecnica principal
     * @param registroProfissional numero de registro profissional unico (CREA, CFT ou matricula)
     * @param ativo                indica se o tecnico esta disponivel para novas ordens
     */
    public Tecnico(String nome, String especialidade, String registroProfissional, boolean ativo) {
        this.nome = nome;
        this.especialidade = especialidade;
        this.registroProfissional = registroProfissional;
        this.ativo = ativo;
        this.criadoEm = Instant.now().toString();
    }

    /**
     * Retorna o identificador numerico gerado pelo SQLite.
     *
     * @return identificador do tecnico
     */
    public Integer getId() {
        return id;
    }

    /**
     * Define o identificador numerico do tecnico.
     *
     * @param id identificador do tecnico
     */
    public void setId(Integer id) {
        this.id = id;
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
     * Retorna a especialidade tecnica principal.
     *
     * @return especialidade do tecnico
     */
    public String getEspecialidade() {
        return especialidade;
    }

    /**
     * Define a especialidade tecnica principal.
     *
     * @param especialidade especialidade do tecnico
     */
    public void setEspecialidade(String especialidade) {
        this.especialidade = especialidade;
    }

    /**
     * Retorna o registro profissional unico do tecnico.
     *
     * @return registro profissional (CREA, CFT ou matricula)
     */
    public String getRegistroProfissional() {
        return registroProfissional;
    }

    /**
     * Define o registro profissional unico do tecnico.
     *
     * @param registroProfissional registro profissional
     */
    public void setRegistroProfissional(String registroProfissional) {
        this.registroProfissional = registroProfissional;
    }

    /**
     * Indica se o tecnico esta ativo para receber atribuicoes.
     *
     * @return {@code true} quando ativo, {@code false} quando inativo
     */
    public boolean isAtivo() {
        return ativo;
    }

    /**
     * Define se o tecnico esta ativo para receber atribuicoes.
     *
     * @param ativo status de disponibilidade do tecnico
     */
    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    /**
     * Retorna o carimbo de data/hora de criacao no formato ISO-8601.
     *
     * @return instante de criacao em ISO-8601
     */
    public String getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o carimbo de data/hora de criacao no formato ISO-8601.
     *
     * @param criadoEm instante de criacao em ISO-8601
     */
    public void setCriadoEm(String criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Tecnico tecnico)) {
            return false;
        }
        return Objects.equals(id, tecnico.id)
                && Objects.equals(registroProfissional, tecnico.registroProfissional);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, registroProfissional);
    }

    @Override
    public String toString() {
        return "Tecnico{id=" + id + ", nome='" + nome + "', registroProfissional='" + registroProfissional + "'}";
    }
}
