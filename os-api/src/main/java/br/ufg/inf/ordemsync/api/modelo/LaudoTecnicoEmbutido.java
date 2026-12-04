package br.ufg.inf.ordemsync.api.modelo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.Objects;

/**
 * Subdocumento embutido em {@link OrdemServicoDocumento} que representa o laudo tecnico 1:1
 * da ordem de servico no modelo documental do MongoDB.
 */
public class LaudoTecnicoEmbutido {

    @NotBlank(message = "O diagnostico do laudo e obrigatorio.")
    private String diagnostico;

    @NotBlank(message = "A causa raiz do laudo e obrigatoria.")
    private String causaRaiz;

    @NotBlank(message = "A solucao do laudo e obrigatoria.")
    private String solucao;

    @Min(value = 0, message = "A garantia em dias nao pode ser negativa.")
    private Integer garantiaDias;

    private String observacoes;

    private Instant emitidoEm;

    private Instant atualizadoEm;

    /**
     * Construtor padrao para Spring Data MongoDB e Jackson.
     */
    public LaudoTecnicoEmbutido() {
    }

    /**
     * Cria um laudo tecnico embutido completo.
     *
     * @param diagnostico  analise tecnica do problema encontrado
     * @param causaRaiz    causa raiz identificada
     * @param solucao      solucao corretiva ou preventiva aplicada
     * @param garantiaDias prazo de garantia em dias
     * @param observacoes  notas complementares
     * @param emitidoEm    instante de emissao inicial
     * @param atualizadoEm instante da ultima revisao
     */
    public LaudoTecnicoEmbutido(
            String diagnostico,
            String causaRaiz,
            String solucao,
            Integer garantiaDias,
            String observacoes,
            Instant emitidoEm,
            Instant atualizadoEm) {
        this.diagnostico = diagnostico;
        this.causaRaiz = causaRaiz;
        this.solucao = solucao;
        this.garantiaDias = garantiaDias;
        this.observacoes = observacoes;
        this.emitidoEm = emitidoEm;
        this.atualizadoEm = atualizadoEm;
    }

    /**
     * Retorna o diagnostico tecnico registrado.
     *
     * @return diagnostico
     */
    public String getDiagnostico() {
        return diagnostico;
    }

    /**
     * Define o diagnostico tecnico registrado.
     *
     * @param diagnostico diagnostico
     */
    public void setDiagnostico(String diagnostico) {
        this.diagnostico = diagnostico;
    }

    /**
     * Retorna a causa raiz identificada.
     *
     * @return causa raiz
     */
    public String getCausaRaiz() {
        return causaRaiz;
    }

    /**
     * Define a causa raiz identificada.
     *
     * @param causaRaiz causa raiz
     */
    public void setCausaRaiz(String causaRaiz) {
        this.causaRaiz = causaRaiz;
    }

    /**
     * Retorna a solucao aplicada.
     *
     * @return solucao
     */
    public String getSolucao() {
        return solucao;
    }

    /**
     * Define a solucao aplicada.
     *
     * @param solucao solucao
     */
    public void setSolucao(String solucao) {
        this.solucao = solucao;
    }

    /**
     * Retorna a garantia concedida em dias.
     *
     * @return garantia em dias
     */
    public Integer getGarantiaDias() {
        return garantiaDias;
    }

    /**
     * Define a garantia concedida em dias.
     *
     * @param garantiaDias garantia em dias
     */
    public void setGarantiaDias(Integer garantiaDias) {
        this.garantiaDias = garantiaDias;
    }

    /**
     * Retorna observacoes complementares do laudo.
     *
     * @return observacoes
     */
    public String getObservacoes() {
        return observacoes;
    }

    /**
     * Define observacoes complementares do laudo.
     *
     * @param observacoes observacoes
     */
    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    /**
     * Retorna o instante de emissao inicial do laudo.
     *
     * @return instante de emissao
     */
    public Instant getEmitidoEm() {
        return emitidoEm;
    }

    /**
     * Define o instante de emissao inicial do laudo.
     *
     * @param emitidoEm instante de emissao
     */
    public void setEmitidoEm(Instant emitidoEm) {
        this.emitidoEm = emitidoEm;
    }

    /**
     * Retorna o instante da ultima atualizacao do laudo.
     *
     * @return instante de atualizacao
     */
    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * Define o instante da ultima atualizacao do laudo.
     *
     * @param atualizadoEm instante de atualizacao
     */
    public void setAtualizadoEm(Instant atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof LaudoTecnicoEmbutido that)) {
            return false;
        }
        return Objects.equals(diagnostico, that.diagnostico)
                && Objects.equals(causaRaiz, that.causaRaiz)
                && Objects.equals(solucao, that.solucao)
                && Objects.equals(garantiaDias, that.garantiaDias);
    }

    @Override
    public int hashCode() {
        return Objects.hash(diagnostico, causaRaiz, solucao, garantiaDias);
    }
}
