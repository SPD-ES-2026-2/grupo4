package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.MetricasOrdensResposta;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators;
import org.springframework.data.mongodb.core.aggregation.ConvertOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Servico analitico que executa Aggregation Pipelines sobre a colecao {@code ordens_servico}
 * utilizando {@link MongoTemplate} para retornar totais por status, faturamento previsto,
 * faturamento concluido e taxa de aprovacao do cliente.
 */
@Service
public class MetricasOrdensService {

    /** Nome da colecao MongoDB consultada pelos pipelines de agregacao. */
    public static final String COLECAO_ORDENS = "ordens_servico";

    private final MongoTemplate mongoTemplate;

    /**
     * Inicializa o servico de metricas com o {@link MongoTemplate} gerenciado pelo Spring Data MongoDB.
     *
     * @param mongoTemplate template de acesso e agregacao do MongoDB
     */
    public MetricasOrdensService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * Executa dois pipelines de agregacao no MongoDB:
     * <ol>
     *   <li>Agrupamento por {@code status} calculando contagem e soma monetaria efetiva
     *       (priorizando {@code valorTotalGeral} quando positivo ou {@code valorEstimado}).</li>
     *   <li>Filtragem de ordens com {@code aprovacaoCliente != null} e agrupamento por
     *       {@code aprovacaoCliente.aprovado} para apuracao da taxa de aprovacao.</li>
     * </ol>
     *
     * @return {@link MetricasOrdensResposta} consolidado com todos os indicadores gerenciais
     */
    public MetricasOrdensResposta calcularMetricas() {
        Map<String, Long> totaisPorStatus = new LinkedHashMap<>();
        for (StatusOrdemServico status : StatusOrdemServico.values()) {
            totaisPorStatus.put(status.name(), 0L);
        }

        Aggregation pipelineStatus = construirPipelineStatusEFaturamento();
        AggregationResults<Document> resultadoStatus = mongoTemplate.aggregate(
                pipelineStatus, COLECAO_ORDENS, Document.class);

        long totalOrdens = 0L;
        BigDecimal faturamentoPrevisto = BigDecimal.ZERO;
        BigDecimal faturamentoConcluido = BigDecimal.ZERO;

        if (resultadoStatus != null) {
            for (Document linha : resultadoStatus.getMappedResults()) {
                String statusNome = linha.getString("_id");
                long quantidade = extrairLong(linha.get("quantidade"));
                BigDecimal valorAcumulado = extrairBigDecimal(linha.get("valorAcumulado"));

                if (statusNome != null && !statusNome.isBlank()) {
                    totaisPorStatus.put(statusNome, quantidade);
                }
                totalOrdens += quantidade;

                if (!StatusOrdemServico.CANCELADA.name().equalsIgnoreCase(statusNome)) {
                    faturamentoPrevisto = faturamentoPrevisto.add(valorAcumulado);
                }
                if (StatusOrdemServico.CONCLUIDA.name().equalsIgnoreCase(statusNome)) {
                    faturamentoConcluido = faturamentoConcluido.add(valorAcumulado);
                }
            }
        }

        Aggregation pipelineAprovacao = construirPipelineTaxaAprovacao();
        AggregationResults<Document> resultadoAprovacao = mongoTemplate.aggregate(
                pipelineAprovacao, COLECAO_ORDENS, Document.class);

        long totalAprovadas = 0L;
        long totalRevisoes = 0L;
        if (resultadoAprovacao != null) {
            for (Document linha : resultadoAprovacao.getMappedResults()) {
                Object chaveAprovado = linha.get("_id");
                long quantidade = extrairLong(linha.get("quantidade"));
                if (Boolean.TRUE.equals(chaveAprovado)) {
                    totalAprovadas += quantidade;
                } else if (Boolean.FALSE.equals(chaveAprovado)) {
                    totalRevisoes += quantidade;
                }
            }
        }

        long totalAvaliacoes = totalAprovadas + totalRevisoes;
        double taxaAprovacao = totalAvaliacoes == 0
                ? 0.0
                : BigDecimal.valueOf(totalAprovadas * 100.0 / totalAvaliacoes)
                        .setScale(2, RoundingMode.HALF_UP)
                        .doubleValue();

        return new MetricasOrdensResposta(
                totalOrdens,
                Map.copyOf(totaisPorStatus),
                faturamentoPrevisto.setScale(2, RoundingMode.HALF_UP),
                faturamentoConcluido.setScale(2, RoundingMode.HALF_UP),
                totalAvaliacoes,
                totalAprovadas,
                totalRevisoes,
                taxaAprovacao);
    }

    /**
     * Constroi o pipeline de agregacao que projeta o valor efetivo da OS e agrupa por {@code status}.
     *
     * @return instancia de {@link Aggregation} pronta para execucao no {@link MongoTemplate}
     */
    public Aggregation construirPipelineStatusEFaturamento() {
        var totalGeralNumerico = ConvertOperators.ToDouble.toDouble(
                ConditionalOperators.ifNull("valorTotalGeral").then(0));
        var estimadoNumerico = ConvertOperators.ToDouble.toDouble(
                ConditionalOperators.ifNull("valorEstimado").then(0));

        return Aggregation.newAggregation(
                Aggregation.project("status")
                        .and(totalGeralNumerico).as("valorGeralNum")
                        .and(estimadoNumerico).as("valorEstimadoNum"),
                Aggregation.project("status")
                        .and(ConditionalOperators.when(Criteria.where("valorGeralNum").gt(0))
                                .thenValueOf("$valorGeralNum")
                                .otherwiseValueOf("$valorEstimadoNum"))
                        .as("valorEfetivo"),
                Aggregation.group("status")
                        .count().as("quantidade")
                        .sum("valorEfetivo").as("valorAcumulado"));
    }

    /**
     * Constroi o pipeline de agregacao que filtra ordens avaliadas pelo cliente e agrupa pela decisao.
     *
     * @return instancia de {@link Aggregation} pronta para execucao no {@link MongoTemplate}
     */
    public Aggregation construirPipelineTaxaAprovacao() {
        return Aggregation.newAggregation(
                Aggregation.match(Criteria.where("aprovacaoCliente").ne(null)),
                Aggregation.group("aprovacaoCliente.aprovado")
                        .count().as("quantidade"));
    }

    private long extrairLong(Object valor) {
        if (valor instanceof Number numero) {
            return numero.longValue();
        }
        return 0L;
    }

    private BigDecimal extrairBigDecimal(Object valor) {
        if (valor == null) {
            return BigDecimal.ZERO;
        }
        if (valor instanceof BigDecimal bd) {
            return bd;
        }
        if (valor instanceof Decimal128 decimal128) {
            return decimal128.bigDecimalValue();
        }
        if (valor instanceof Number numero) {
            return BigDecimal.valueOf(numero.doubleValue());
        }
        try {
            return new BigDecimal(valor.toString().trim());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
