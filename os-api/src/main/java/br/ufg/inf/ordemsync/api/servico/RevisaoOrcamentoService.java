package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.excecao.RecursoNaoEncontradoException;
import br.ufg.inf.ordemsync.api.modelo.ItemOrdemEmbutido;
import br.ufg.inf.ordemsync.api.modelo.MigradorSchemaOS;
import br.ufg.inf.ordemsync.api.modelo.OrdemServicoDocumento;
import br.ufg.inf.ordemsync.api.modelo.RevisaoOrcamento;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import br.ufg.inf.ordemsync.api.repositorio.OrdemServicoMongoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Servico responsavel pelo Computed Pattern (totais pre-computados de pecas, servicos e geral)
 * e pelo Document Versioning Pattern ({@code historicoRevisoes[]}) em {@link OrdemServicoDocumento}.
 * Cada alteracao relevante de itens, valores ou status acrescenta um novo snapshot imutavel
 * ({@code v1}, {@code v2}, {@code v3}...) sem jamais sobrescrever revisoes anteriores.
 */
@Service
public class RevisaoOrcamentoService {

    private final OrdemServicoMongoRepository ordemRepositorio;
    private final MigradorSchemaOS migradorSchemaOS;

    /**
     * Inicializa o servico de revisoes imutaveis de orcamento.
     *
     * @param ordemRepositorio repositorio da colecao {@code ordens_servico}
     * @param migradorSchemaOS migrador de schema v1 para v2
     */
    public RevisaoOrcamentoService(
            OrdemServicoMongoRepository ordemRepositorio,
            MigradorSchemaOS migradorSchemaOS) {
        this.ordemRepositorio = ordemRepositorio;
        this.migradorSchemaOS = migradorSchemaOS;
    }

    /**
     * Recalcula os subtotais de todos os itens embutidos e atualiza os campos pre-computados
     * {@code valorTotalPecas}, {@code valorTotalServicos} e {@code valorTotalGeral}.
     *
     * @param documento ordem de servico cujo orcamento sera recalculado
     */
    public void recalcularTotais(OrdemServicoDocumento documento) {
        if (documento != null) {
            documento.recalcularTotaisComputados();
        }
    }

    /**
     * Captura uma fotografia leve do estado atual de itens, valores e status antes de uma alteracao
     * para detectar se uma nova revisao imutavel deve ser gravada.
     *
     * @param documento ordem de servico antes da alteracao
     * @return estado capturado
     */
    public EstadoOrcamento capturarEstado(OrdemServicoDocumento documento) {
        if (documento == null) {
            return new EstadoOrcamento(null, BigDecimal.ZERO, BigDecimal.ZERO, List.of());
        }
        List<ItemOrdemEmbutido> copiaItens = new ArrayList<>();
        if (documento.getItens() != null) {
            for (ItemOrdemEmbutido item : documento.getItens()) {
                if (item != null) {
                    copiaItens.add(item.copiar());
                }
            }
        }
        return new EstadoOrcamento(
                documento.getStatus(),
                normalizarValor(documento.getValorEstimado()),
                normalizarValor(documento.getValorTotalGeral()),
                copiaItens);
    }

    /**
     * Registra o snapshot inicial ({@code v1}) na abertura da ordem de servico apos o recalculo dos totais.
     *
     * @param documento ordem de servico recem criada
     * @param autor     identificacao do responsavel ou sistema
     * @param instante  instante UTC de gravacao
     * @return revisao {@code v1} gravada
     */
    public RevisaoOrcamento registrarRevisaoInicial(
            OrdemServicoDocumento documento,
            String autor,
            Instant instante) {
        recalcularTotais(documento);
        return anexarNovaRevisao(documento, "ABERTURA", autor, instante);
    }

    /**
     * Compara o estado anterior com o estado atual da ordem de servico e, caso tenha ocorrido
     * alteracao em itens, valor estimado, valor total geral ou status (ou caso o historico ainda
     * esteja vazio), grava um novo snapshot imutavel sequencial ({@code v1}, {@code v2}, {@code v3}...).
     *
     * @param documento      ordem de servico apos a alteracao
     * @param estadoAnterior estado capturado antes da alteracao
     * @param motivo         motivo descritivo da revisao
     * @param autor          responsavel pela alteracao
     * @param instante       instante UTC da operacao
     * @return nova {@link RevisaoOrcamento} anexada ou {@code null} se nada relevante mudou
     */
    public RevisaoOrcamento registrarSnapshotSeAlterado(
            OrdemServicoDocumento documento,
            EstadoOrcamento estadoAnterior,
            String motivo,
            String autor,
            Instant instante) {
        recalcularTotais(documento);
        boolean semHistorico = documento.getHistoricoRevisoes() == null
                || documento.getHistoricoRevisoes().isEmpty();
        if (!semHistorico && !houveAlteracaoRelevante(estadoAnterior, documento)) {
            return null;
        }
        return anexarNovaRevisao(documento, motivo, autor, instante);
    }

    /**
     * Retorna a lista ordenada e nao modificavel de todas as revisoes imutaveis de orcamento
     * de uma ordem de servico identificada pelo ObjectId no MongoDB.
     *
     * @param ordemId identificador da ordem de servico no MongoDB
     * @return lista imutavel de {@link RevisaoOrcamento}
     * @throws RecursoNaoEncontradoException caso a ordem de servico nao exista
     */
    public List<RevisaoOrcamento> listarRevisoes(String ordemId) {
        OrdemServicoDocumento documento = ordemRepositorio.findById(ordemId)
                .map(migradorSchemaOS::migrarSeNecessario)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ordem de servico nao encontrada com ID: " + ordemId));
        List<RevisaoOrcamento> revisoes = documento.getHistoricoRevisoes();
        return revisoes == null ? List.of() : Collections.unmodifiableList(revisoes);
    }

    private RevisaoOrcamento anexarNovaRevisao(
            OrdemServicoDocumento documento,
            String motivo,
            String autor,
            Instant instante) {
        int proximaVersao = (documento.getHistoricoRevisoes() != null
                ? documento.getHistoricoRevisoes().size()
                : 0) + 1;
        RevisaoOrcamento revisao = new RevisaoOrcamento(
                proximaVersao,
                instante != null ? instante : Instant.now(),
                autor,
                motivo,
                documento.getStatus(),
                documento.getValorEstimado(),
                documento.getValorTotalPecas(),
                documento.getValorTotalServicos(),
                documento.getValorTotalGeral(),
                documento.getItens());
        documento.adicionarRevisaoOrcamento(revisao);
        return revisao;
    }

    private boolean houveAlteracaoRelevante(EstadoOrcamento anterior, OrdemServicoDocumento atual) {
        if (anterior == null) {
            return true;
        }
        if (anterior.status() != atual.getStatus()) {
            return true;
        }
        if (normalizarValor(anterior.valorEstimado()).compareTo(normalizarValor(atual.getValorEstimado())) != 0) {
            return true;
        }
        if (normalizarValor(anterior.valorTotalGeral()).compareTo(normalizarValor(atual.getValorTotalGeral())) != 0) {
            return true;
        }
        List<ItemOrdemEmbutido> itensAtuais = atual.getItens() != null ? atual.getItens() : List.of();
        return !Objects.equals(anterior.itens(), itensAtuais);
    }

    private BigDecimal normalizarValor(BigDecimal valor) {
        return valor != null ? valor : BigDecimal.ZERO;
    }

    /**
     * Registro auxiliar que representa o estado comparavel do orcamento antes de uma operacao.
     *
     * @param status          status vigente antes da alteracao
     * @param valorEstimado   valor estimado vigente
     * @param valorTotalGeral total computado vigente
     * @param itens           copia dos itens vigentes
     */
    public record EstadoOrcamento(
            StatusOrdemServico status,
            BigDecimal valorEstimado,
            BigDecimal valorTotalGeral,
            List<ItemOrdemEmbutido> itens) {
    }
}
