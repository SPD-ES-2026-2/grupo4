package br.ufg.inf.ordemsync.api.modelo;

import jakarta.validation.constraints.NotBlank;

import java.util.Objects;

/**
 * Par estruturado chave/valor/unidade utilizado no Attribute Pattern para fichas tecnicas dinamicas.
 */
public class AtributoDinamico {

    @NotBlank(message = "A chave do atributo dinamico e obrigatoria.")
    private String chave;

    @NotBlank(message = "O valor do atributo dinamico e obrigatorio.")
    private String valor;

    private String unidade;

    /**
     * Construtor padrao para desserializacao JSON/XML e Spring Data MongoDB.
     */
    public AtributoDinamico() {
    }

    /**
     * Cria um atributo tecnico dinamico.
     *
     * @param chave   nome tecnico do atributo (ex.: {@code potencia_nominal})
     * @param valor   valor medido ou informado (ex.: {@code 2200})
     * @param unidade unidade de medida opcional (ex.: {@code W}, {@code PSI}, {@code mm})
     */
    public AtributoDinamico(String chave, String valor, String unidade) {
        this.chave = chave;
        this.valor = valor;
        this.unidade = unidade;
    }

    /**
     * Retorna o nome da chave tecnica.
     *
     * @return chave do atributo
     */
    public String getChave() {
        return chave;
    }

    /**
     * Define o nome da chave tecnica.
     *
     * @param chave chave do atributo
     */
    public void setChave(String chave) {
        this.chave = chave;
    }

    /**
     * Retorna o valor do atributo.
     *
     * @return valor informado
     */
    public String getValor() {
        return valor;
    }

    /**
     * Define o valor do atributo.
     *
     * @param valor valor informado
     */
    public void setValor(String valor) {
        this.valor = valor;
    }

    /**
     * Retorna a unidade de medida associada ao valor.
     *
     * @return unidade de medida ou vazio
     */
    public String getUnidade() {
        return unidade;
    }

    /**
     * Define a unidade de medida associada ao valor.
     *
     * @param unidade unidade de medida
     */
    public void setUnidade(String unidade) {
        this.unidade = unidade;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof AtributoDinamico that)) {
            return false;
        }
        return Objects.equals(chave, that.chave)
                && Objects.equals(valor, that.valor)
                && Objects.equals(unidade, that.unidade);
    }

    @Override
    public int hashCode() {
        return Objects.hash(chave, valor, unidade);
    }
}
