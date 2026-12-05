package br.ufg.inf.ordemsync.api.modelo;

import java.time.Instant;
import java.util.Objects;

/**
 * Registro cronologico embutido na colecao {@code linhaDoTempo[]} de {@link OrdemServicoDocumento},
 * auditando abertura, transicoes de status, alteracoes de ficha tecnica, emissao de laudo e migracoes de schema.
 */
public class EventoLinhaTempo {

    private Instant instante;
    private String tipo;
    private String statusAnterior;
    private String statusNovo;
    private String descricao;
    private String autor;

    /**
     * Construtor padrao para Spring Data MongoDB e Jackson.
     */
    public EventoLinhaTempo() {
    }

    /**
     * Cria um evento auditavel da linha do tempo de uma ordem de servico.
     *
     * @param instante       data/hora UTC do evento
     * @param tipo           categoria do evento (ex.: {@code ABERTURA}, {@code MUDANCA_STATUS}, {@code MIGRACAO_SCHEMA})
     * @param statusAnterior status anterior da OS, quando aplicavel
     * @param statusNovo     novo status da OS, quando aplicavel
     * @param descricao      descricao objetiva do ocorrido
     * @param autor          responsavel ou componente que originou o evento
     */
    public EventoLinhaTempo(
            Instant instante,
            String tipo,
            String statusAnterior,
            String statusNovo,
            String descricao,
            String autor) {
        this.instante = instante != null ? instante : Instant.now();
        this.tipo = tipo;
        this.statusAnterior = statusAnterior;
        this.statusNovo = statusNovo;
        this.descricao = descricao;
        this.autor = autor;
    }

    /**
     * Retorna o instante UTC em que o evento ocorreu.
     *
     * @return instante do evento
     */
    public Instant getInstante() {
        return instante;
    }

    /**
     * Define o instante UTC do evento.
     *
     * @param instante instante do evento
     */
    public void setInstante(Instant instante) {
        this.instante = instante;
    }

    /**
     * Retorna o tipo logico do evento.
     *
     * @return tipo do evento
     */
    public String getTipo() {
        return tipo;
    }

    /**
     * Define o tipo logico do evento.
     *
     * @param tipo tipo do evento
     */
    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    /**
     * Retorna o status anterior associado a uma transicao.
     *
     * @return status anterior ou {@code null}
     */
    public String getStatusAnterior() {
        return statusAnterior;
    }

    /**
     * Define o status anterior associado a uma transicao.
     *
     * @param statusAnterior status anterior
     */
    public void setStatusAnterior(String statusAnterior) {
        this.statusAnterior = statusAnterior;
    }

    /**
     * Retorna o novo status associado a uma transicao.
     *
     * @return status novo ou {@code null}
     */
    public String getStatusNovo() {
        return statusNovo;
    }

    /**
     * Define o novo status associado a uma transicao.
     *
     * @param statusNovo status novo
     */
    public void setStatusNovo(String statusNovo) {
        this.statusNovo = statusNovo;
    }

    /**
     * Retorna a descricao do evento.
     *
     * @return descricao
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Define a descricao do evento.
     *
     * @param descricao descricao
     */
    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna o autor ou sistema originador do evento.
     *
     * @return autor do evento
     */
    public String getAutor() {
        return autor;
    }

    /**
     * Define o autor ou sistema originador do evento.
     *
     * @param autor autor do evento
     */
    public void setAutor(String autor) {
        this.autor = autor;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof EventoLinhaTempo that)) {
            return false;
        }
        return Objects.equals(instante, that.instante)
                && Objects.equals(tipo, that.tipo)
                && Objects.equals(descricao, that.descricao);
    }

    @Override
    public int hashCode() {
        return Objects.hash(instante, tipo, descricao);
    }
}
