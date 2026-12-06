package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.MetricasOrdensResposta;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do MetricasOrdensService (Aggregation Pipeline via MongoTemplate)")
class MetricasOrdensServiceTest {

    @Mock
    private MongoTemplate mongoTemplate;

    private MetricasOrdensService servico;

    @BeforeEach
    void configurar() {
        servico = new MetricasOrdensService(mongoTemplate);
    }

    @Test
    @DisplayName("Deve consolidar totais por status, faturamento previsto excluindo canceladas e taxa de aprovacao")
    void deveCalcularMetricasAgregadasCorretamente() {
        List<Document> linhasStatus = List.of(
                new Document("_id", "ABERTA").append("quantidade", 2).append("valorAcumulado", 500.00),
                new Document("_id", "AGUARDANDO_APROVACAO").append("quantidade", 1).append("valorAcumulado", 950.50),
                new Document("_id", "EM_EXECUCAO").append("quantidade", 2).append("valorAcumulado", 1200.00),
                new Document("_id", "CONCLUIDA").append("quantidade", 3).append("valorAcumulado", 2400.00),
                new Document("_id", "CANCELADA").append("quantidade", 1).append("valorAcumulado", 800.00));

        List<Document> linhasAprovacao = List.of(
                new Document("_id", true).append("quantidade", 3),
                new Document("_id", false).append("quantidade", 1));

        AggregationResults<Document> resStatus = new AggregationResults<>(linhasStatus, new Document());
        AggregationResults<Document> resAprovacao = new AggregationResults<>(linhasAprovacao, new Document());

        when(mongoTemplate.aggregate(any(Aggregation.class), eq(MetricasOrdensService.COLECAO_ORDENS), eq(Document.class)))
                .thenReturn(resStatus)
                .thenReturn(resAprovacao);

        MetricasOrdensResposta metricas = servico.calcularMetricas();

        assertEquals(9L, metricas.totalOrdens());
        assertEquals(2L, metricas.totaisPorStatus().get("ABERTA"));
        assertEquals(0L, metricas.totaisPorStatus().get("EM_DIAGNOSTICO"));
        assertEquals(1L, metricas.totaisPorStatus().get("AGUARDANDO_APROVACAO"));
        assertEquals(2L, metricas.totaisPorStatus().get("EM_EXECUCAO"));
        assertEquals(3L, metricas.totaisPorStatus().get("CONCLUIDA"));
        assertEquals(1L, metricas.totaisPorStatus().get("CANCELADA"));

        // 500.00 + 950.50 + 1200.00 + 2400.00 = 5050.50 (CANCELADA de 800.00 excluida)
        assertEquals(new BigDecimal("5050.50"), metricas.faturamentoPrevisto());
        assertEquals(new BigDecimal("2400.00"), metricas.faturamentoConcluido());
        assertEquals(4L, metricas.totalAvaliacoesCliente());
        assertEquals(3L, metricas.totalAprovadasCliente());
        assertEquals(1L, metricas.totalRevisoesSolicitadas());
        assertEquals(75.0, metricas.taxaAprovacao());
    }

    @Test
    @DisplayName("Deve retornar zeros seguros quando a colecao ordens_servico estiver vazia")
    void deveRetornarZerosQuandoColecaoVazia() {
        AggregationResults<Document> vazio = new AggregationResults<>(List.of(), new Document());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq(MetricasOrdensService.COLECAO_ORDENS), eq(Document.class)))
                .thenReturn(vazio)
                .thenReturn(vazio);

        MetricasOrdensResposta metricas = servico.calcularMetricas();

        assertEquals(0L, metricas.totalOrdens());
        assertEquals(new BigDecimal("0.00"), metricas.faturamentoPrevisto());
        assertEquals(new BigDecimal("0.00"), metricas.faturamentoConcluido());
        assertEquals(0.0, metricas.taxaAprovacao());
        assertEquals(6, metricas.totaisPorStatus().size());
    }
}
