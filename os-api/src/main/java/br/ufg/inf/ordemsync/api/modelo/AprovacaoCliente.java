package br.ufg.inf.ordemsync.api.modelo;

import java.time.Instant;
import java.util.Objects;

/**
 * Subdocumento embutido em {@link OrdemServicoDocumento} que registra a decisao formal
 * do cliente (aprovacao de orcamento ou solicitacao de revisao) realizada via portal publico.
 */
public class AprovacaoCliente {

    private boolean aprovado;
    private String comentario;
    private String nomeCliente;
    private Integer versaoOrcamento;
    private Instant decididoEm;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB e Jackson.
     */
    public AprovacaoCliente() {
    }

    /**
     * Cria um registro de decisao do cliente sobre o orcamento da ordem de servico.
     *
     * @param aprovado        {@code true} se o orcamento foi aprovado; {@code false} se solicitada revisao
     * @param comentario      comentario opcional informado pelo cliente
     * @param nomeCliente     nome do cliente ou responsavel pela decisao
     * @param versaoOrcamento numero da revisao de orcamento avaliada (ex.: {@code 1}, {@code 2})
     * @param decididoEm      instante UTC em que a decisao foi registrada
     */
    public AprovacaoCliente(
            boolean aprovado,
            String comentario,
            String nomeCliente,
            Integer versaoOrcamento,
            Instant decididoEm) {
        this.aprovado = aprovado;
        this.comentario = comentario;
        this.nomeCliente = nomeCliente;
        this.versaoOrcamento = versaoOrcamento;
        this.decididoEm = decididoEm;
    }

    /**
     * Indica se o cliente aprovou o orcamento apresentado.
     *
     * @return {@code true} para aprovacao; {@code false} para solicitacao de revisao
     */
    public boolean isAprovado() {
        return aprovado;
    }

    /**
     * Define se o cliente aprovou o orcamento.
     *
     * @param aprovado indicador de aprovacao
     */
    public void setAprovado(boolean aprovado) {
        this.aprovado = aprovado;
    }

    /**
     * Retorna o comentario opcional enviado pelo cliente.
     *
     * @return comentario do cliente
     */
    public String getComentario() {
        return comentario;
    }

    /**
     * Define o comentario enviado pelo cliente.
     *
     * @param comentario comentario do cliente
     */
    public void setComentario(String comentario) {
        this.comentario = comentario;
    }

    /**
     * Retorna o nome do cliente ou responsavel que registrou a decisao.
     *
     * @return nome do cliente
     */
    public String getNomeCliente() {
        return nomeCliente;
    }

    /**
     * Define o nome do cliente ou responsavel que registrou a decisao.
     *
     * @param nomeCliente nome do cliente
     */
    public void setNomeCliente(String nomeCliente) {
        this.nomeCliente = nomeCliente;
    }

    /**
     * Retorna o numero da versao de revisao de orcamento avaliada pelo cliente.
     *
     * @return versao do orcamento avaliado
     */
    public Integer getVersaoOrcamento() {
        return versaoOrcamento;
    }

    /**
     * Define o numero da versao de revisao de orcamento avaliada pelo cliente.
     *
     * @param versaoOrcamento versao do orcamento
     */
    public void setVersaoOrcamento(Integer versaoOrcamento) {
        this.versaoOrcamento = versaoOrcamento;
    }

    /**
     * Retorna o instante UTC da decisao do cliente.
     *
     * @return instante da decisao
     */
    public Instant getDecididoEm() {
        return decididoEm;
    }

    /**
     * Define o instante UTC da decisao do cliente.
     *
     * @param decididoEm instante da decisao
     */
    public void setDecididoEm(Instant decididoEm) {
        this.decididoEm = decididoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof AprovacaoCliente that)) {
            return false;
        }
        return aprovado == that.aprovado
                && Objects.equals(comentario, that.comentario)
                && Objects.equals(nomeCliente, that.nomeCliente)
                && Objects.equals(versaoOrcamento, that.versaoOrcamento)
                && Objects.equals(decididoEm, that.decididoEm);
    }

    @Override
    public int hashCode() {
        return Objects.hash(aprovado, comentario, nomeCliente, versaoOrcamento, decididoEm);
    }
}
