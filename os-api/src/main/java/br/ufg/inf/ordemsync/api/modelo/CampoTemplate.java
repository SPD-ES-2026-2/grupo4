package br.ufg.inf.ordemsync.api.modelo;

import jakarta.validation.constraints.NotBlank;

import java.util.Objects;

/**
 * Definicao de um campo tecnico sugerido ou obrigatorio dentro de um {@link TemplateCategoriaDocumento}.
 */
public class CampoTemplate {

    @NotBlank(message = "A chave do campo do template e obrigatoria.")
    private String chave;

    @NotBlank(message = "O rotulo de exibicao do campo e obrigatorio.")
    private String rotulo;

    private String unidade;

    private boolean obrigatorio;

    /**
     * Construtor padrao para desserializacao JSON/XML e Spring Data MongoDB.
     */
    public CampoTemplate() {
    }

    /**
     * Cria uma definicao de campo tecnico de template.
     *
     * @param chave       identificador tecnico do campo
     * @param rotulo      rotulo amigavel exibido na interface
     * @param unidade     unidade de medida opcional
     * @param obrigatorio indica se o preenchimento do campo e obrigatorio
     */
    public CampoTemplate(String chave, String rotulo, String unidade, boolean obrigatorio) {
        this.chave = chave;
        this.rotulo = rotulo;
        this.unidade = unidade;
        this.obrigatorio = obrigatorio;
    }

    /**
     * Retorna a chave tecnica do campo.
     *
     * @return chave do campo
     */
    public String getChave() {
        return chave;
    }

    /**
     * Define a chave tecnica do campo.
     *
     * @param chave chave do campo
     */
    public void setChave(String chave) {
        this.chave = chave;
    }

    /**
     * Retorna o rotulo de exibicao do campo.
     *
     * @return rotulo amigavel
     */
    public String getRotulo() {
        return rotulo;
    }

    /**
     * Define o rotulo de exibicao do campo.
     *
     * @param rotulo rotulo amigavel
     */
    public void setRotulo(String rotulo) {
        this.rotulo = rotulo;
    }

    /**
     * Retorna a unidade de medida sugerida para o campo.
     *
     * @return unidade de medida
     */
    public String getUnidade() {
        return unidade;
    }

    /**
     * Define a unidade de medida sugerida para o campo.
     *
     * @param unidade unidade de medida
     */
    public void setUnidade(String unidade) {
        this.unidade = unidade;
    }

    /**
     * Indica se o campo e de preenchimento obrigatorio.
     *
     * @return {@code true} quando obrigatorio
     */
    public boolean isObrigatorio() {
        return obrigatorio;
    }

    /**
     * Define se o campo e de preenchimento obrigatorio.
     *
     * @param obrigatorio indicador de obrigatoriedade
     */
    public void setObrigatorio(boolean obrigatorio) {
        this.obrigatorio = obrigatorio;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof CampoTemplate that)) {
            return false;
        }
        return obrigatorio == that.obrigatorio
                && Objects.equals(chave, that.chave)
                && Objects.equals(rotulo, that.rotulo)
                && Objects.equals(unidade, that.unidade);
    }

    @Override
    public int hashCode() {
        return Objects.hash(chave, rotulo, unidade, obrigatorio);
    }
}
