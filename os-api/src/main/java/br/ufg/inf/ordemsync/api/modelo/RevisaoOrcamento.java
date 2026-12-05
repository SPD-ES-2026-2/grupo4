package br.ufg.inf.ordemsync.api.modelo;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Snapshot imutavel de uma revisao de orcamento armazenada em
 * {@link OrdemServicoDocumento#getHistoricoRevisoes()} (Document Versioning Pattern).
 * Cada revisao ({@code v1}, {@code v2}, {@code v3}...) preserva integralmente os itens,
 * totais pre-computados, valor estimado e status vigentes no instante da gravacao.
 */
public class RevisaoOrcamento {

    private int versao;
    private Instant registradaEm;
    private String autor;
    private String motivo;
    private StatusOrdemServico statusNoMomento;
    private BigDecimal valorEstimado;
    private BigDecimal valorTotalPecas;
    private BigDecimal valorTotalServicos;
    private BigDecimal valorTotalGeral;
    private List<ItemOrdemEmbutido> itensSnapshot = new ArrayList<>();

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB e Jackson na leitura.
     */
    public RevisaoOrcamento() {
    }

    /**
     * Constroi um snapshot imutavel de revisao copiando defensivamente a lista de itens.
     *
     * @param versao             numero sequencial da revisao ({@code 1}, {@code 2}, {@code 3}...)
     * @param registradaEm       instante UTC de gravacao do snapshot
     * @param autor              identificacao do autor ou sistema responsavel pela alteracao
     * @param motivo             motivo da geracao da revisao (ex.: {@code ATUALIZACAO_ITENS}, {@code MUDANCA_STATUS})
     * @param statusNoMomento    status da ordem de servico no momento do snapshot
     * @param valorEstimado      valor estimado vigente
     * @param valorTotalPecas    total pre-computado de pecas
     * @param valorTotalServicos total pre-computado de servicos
     * @param valorTotalGeral    total geral pre-computado (pecas + servicos)
     * @param itens              lista de itens a fotografar de forma independente
     */
    public RevisaoOrcamento(
            int versao,
            Instant registradaEm,
            String autor,
            String motivo,
            StatusOrdemServico statusNoMomento,
            BigDecimal valorEstimado,
            BigDecimal valorTotalPecas,
            BigDecimal valorTotalServicos,
            BigDecimal valorTotalGeral,
            List<ItemOrdemEmbutido> itens) {
        this.versao = versao;
        this.registradaEm = registradaEm != null ? registradaEm : Instant.now();
        this.autor = autor != null && !autor.isBlank() ? autor : "Sistema";
        this.motivo = motivo != null && !motivo.isBlank() ? motivo : "ATUALIZACAO_ORCAMENTO";
        this.statusNoMomento = statusNoMomento;
        this.valorEstimado = valorEstimado != null ? valorEstimado : BigDecimal.ZERO;
        this.valorTotalPecas = valorTotalPecas != null ? valorTotalPecas : BigDecimal.ZERO;
        this.valorTotalServicos = valorTotalServicos != null ? valorTotalServicos : BigDecimal.ZERO;
        this.valorTotalGeral = valorTotalGeral != null ? valorTotalGeral : BigDecimal.ZERO;
        this.itensSnapshot = copiarDefensivamente(itens);
    }

    private List<ItemOrdemEmbutido> copiarDefensivamente(List<ItemOrdemEmbutido> origem) {
        if (origem == null || origem.isEmpty()) {
            return new ArrayList<>();
        }
        List<ItemOrdemEmbutido> copia = new ArrayList<>(origem.size());
        for (ItemOrdemEmbutido item : origem) {
            if (item != null) {
                copia.add(item.copiar());
            }
        }
        return copia;
    }

    /** @return numero sequencial da revisao (1, 2, 3...) */
    public int getVersao() {
        return versao;
    }

    /** @return instante UTC do snapshot */
    public Instant getRegistradaEm() {
        return registradaEm;
    }

    /** @return autor da alteracao */
    public String getAutor() {
        return autor;
    }

    /** @return motivo do snapshot */
    public String getMotivo() {
        return motivo;
    }

    /** @return status da OS no instante da revisao */
    public StatusOrdemServico getStatusNoMomento() {
        return statusNoMomento;
    }

    /** @return valor estimado vigente na revisao */
    public BigDecimal getValorEstimado() {
        return valorEstimado;
    }

    /** @return total de pecas na revisao */
    public BigDecimal getValorTotalPecas() {
        return valorTotalPecas;
    }

    /** @return total de servicos na revisao */
    public BigDecimal getValorTotalServicos() {
        return valorTotalServicos;
    }

    /** @return total geral do orcamento na revisao */
    public BigDecimal getValorTotalGeral() {
        return valorTotalGeral;
    }

    /**
     * Retorna visao nao modificavel da copia dos itens registrados nesta revisao.
     *
     * @return lista imutavel de {@link ItemOrdemEmbutido}
     */
    public List<ItemOrdemEmbutido> getItensSnapshot() {
        return itensSnapshot == null ? List.of() : Collections.unmodifiableList(itensSnapshot);
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof RevisaoOrcamento that)) {
            return false;
        }
        return versao == that.versao && Objects.equals(registradaEm, that.registradaEm);
    }

    @Override
    public int hashCode() {
        return Objects.hash(versao, registradaEm);
    }
}
