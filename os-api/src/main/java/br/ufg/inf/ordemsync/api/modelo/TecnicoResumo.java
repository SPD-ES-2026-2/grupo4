package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Objects;

/**
 * Extended Reference embutida em {@link OrdemServicoDocumento} com os dados essenciais
 * do tecnico responsavel pelo atendimento.
 */
public class TecnicoResumo {

    @Field("id")
    private String id;
    private Integer idSql;
    private String nome;
    private String especialidade;
    private String registroProfissional;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB e Jackson.
     */
    public TecnicoResumo() {
    }

    /**
     * Cria uma referencia estendida de tecnico.
     *
     * @param id                   identificador do tecnico no MongoDB
     * @param idSql                identificador correlacionado no SQLite
     * @param nome                 nome completo do tecnico
     * @param especialidade        especialidade principal
     * @param registroProfissional registro profissional (CREA, CFT ou matricula)
     */
    public TecnicoResumo(
            String id,
            Integer idSql,
            String nome,
            String especialidade,
            String registroProfissional) {
        this.id = id;
        this.idSql = idSql;
        this.nome = nome;
        this.especialidade = especialidade;
        this.registroProfissional = registroProfissional;
    }

    /**
     * Constroi um {@link TecnicoResumo} a partir de um {@link TecnicoDocumento}.
     *
     * @param tecnico documento completo do tecnico
     * @return resumo embutivel na ordem de servico
     */
    public static TecnicoResumo deDocumento(TecnicoDocumento tecnico) {
        return new TecnicoResumo(
                tecnico.getId(),
                tecnico.getIdSql(),
                tecnico.getNome(),
                tecnico.getEspecialidade(),
                tecnico.getRegistroProfissional());
    }

    /**
     * Retorna o ID do tecnico no MongoDB.
     *
     * @return identificador MongoDB
     */
    public String getId() {
        return id;
    }

    /**
     * Define o ID do tecnico no MongoDB.
     *
     * @param id identificador MongoDB
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Retorna o ID correlacionado do tecnico no SQLite.
     *
     * @return ID SQLite
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o ID correlacionado do tecnico no SQLite.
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
     * Retorna o registro profissional do tecnico.
     *
     * @return registro profissional
     */
    public String getRegistroProfissional() {
        return registroProfissional;
    }

    /**
     * Define o registro profissional do tecnico.
     *
     * @param registroProfissional registro profissional
     */
    public void setRegistroProfissional(String registroProfissional) {
        this.registroProfissional = registroProfissional;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof TecnicoResumo that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(registroProfissional, that.registroProfissional);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, registroProfissional);
    }
}
