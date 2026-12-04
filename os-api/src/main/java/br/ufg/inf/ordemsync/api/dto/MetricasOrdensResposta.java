package br.ufg.inf.ordemsync.api.dto;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Resposta agregada de {@code GET /api/v1/ordens-servico/metricas}, calculada via
 * Aggregation Pipeline ({@code MongoTemplate}) sobre a colecao {@code ordens_servico}.
 *
 * @param totalOrdens               quantidade total de ordens de servico no MongoDB
 * @param totaisPorStatus           mapa com contagem de ordens agrupadas por status
 * @param faturamentoPrevisto       soma monetaria (em BRL) das ordens nao canceladas
 * @param faturamentoConcluido      soma monetaria (em BRL) das ordens concluidas
 * @param totalAvaliacoesCliente    total de ordens com decisao formal do cliente registrada
 * @param totalAprovadasCliente     total de ordens aprovadas pelo cliente
 * @param totalRevisoesSolicitadas  total de ordens em que o cliente solicitou revisao
 * @param taxaAprovacao             percentual de aprovacao do cliente (0,00 a 100,00)
 */
public record MetricasOrdensResposta(
        long totalOrdens,
        Map<String, Long> totaisPorStatus,
        BigDecimal faturamentoPrevisto,
        BigDecimal faturamentoConcluido,
        long totalAvaliacoesCliente,
        long totalAprovadasCliente,
        long totalRevisoesSolicitadas,
        double taxaAprovacao) {
}
