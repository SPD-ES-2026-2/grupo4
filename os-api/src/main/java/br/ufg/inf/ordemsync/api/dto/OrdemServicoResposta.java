package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.AprovacaoCliente;
import br.ufg.inf.ordemsync.api.modelo.AtivoResumo;
import br.ufg.inf.ordemsync.api.modelo.ClienteResumo;
import br.ufg.inf.ordemsync.api.modelo.EventoLinhaTempo;
import br.ufg.inf.ordemsync.api.modelo.FichaTecnicaBase;
import br.ufg.inf.ordemsync.api.modelo.ItemOrdemEmbutido;
import br.ufg.inf.ordemsync.api.modelo.LaudoTecnicoEmbutido;
import br.ufg.inf.ordemsync.api.modelo.OrdemServicoDocumento;
import br.ufg.inf.ordemsync.api.modelo.PrioridadeOS;
import br.ufg.inf.ordemsync.api.modelo.RevisaoOrcamento;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import br.ufg.inf.ordemsync.api.modelo.TecnicoResumo;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Representacao REST de uma ordem de servico retornada em JSON ou XML pela {@code os-api},
 * contemplando itens N:M embutidos, totais pre-computados (Computed Pattern) e historico
 * imutavel de revisoes de orcamento ({@code historicoRevisoes[]}).
 *
 * @param id                 ObjectId hexadecimal no MongoDB
 * @param idSql              identificador correlacionado no SQLite
 * @param protocolo          codigo de protocolo unico ({@code OS-2026-NNNN})
 * @param status             status atual no ciclo de vida
 * @param prioridade         nivel de prioridade
 * @param categoria          codigo da categoria associada
 * @param titulo             titulo resumido
 * @param problemaRelatado   problema relatado pelo cliente
 * @param observacoes        observacoes gerais
 * @param valorEstimado      valor estimado inicial em reais
 * @param valorTotalPecas    total pre-computado de pecas em reais
 * @param valorTotalServicos total pre-computado de servicos em reais
 * @param valorTotalGeral    total geral pre-computado do orcamento em reais
 * @param cliente            Extended Reference do cliente
 * @param ativo              Extended Reference do ativo
 * @param tecnico            Extended Reference do tecnico responsavel
 * @param fichaTecnica       ficha tecnica polimorfica embutida
 * @param laudoTecnico       laudo tecnico 1:1 embutido
 * @param aprovacaoCliente   decisao formal do cliente sobre o orcamento
 * @param itens              lista de itens N:M (pecas e servicos) embutidos
 * @param historicoRevisoes  snapshots imutaveis de revisoes de orcamento (v1, v2, v3...)
 * @param linhaDoTempo       historico cronologico de eventos da OS
 * @param versaoSchema       versao atual do schema documental (atual 2)
 * @param abertaEm           instante de abertura em UTC
 * @param atualizadaEm       instante da ultima atualizacao em UTC
 * @param concluidaEm        instante de conclusao em UTC
 */
public record OrdemServicoResposta(
        String id,
        Integer idSql,
        String protocolo,
        StatusOrdemServico status,
        PrioridadeOS prioridade,
        String categoria,
        String titulo,
        String problemaRelatado,
        String observacoes,
        BigDecimal valorEstimado,
        BigDecimal valorTotalPecas,
        BigDecimal valorTotalServicos,
        BigDecimal valorTotalGeral,
        ClienteResumo cliente,
        AtivoResumo ativo,
        TecnicoResumo tecnico,
        FichaTecnicaBase fichaTecnica,
        LaudoTecnicoEmbutido laudoTecnico,
        AprovacaoCliente aprovacaoCliente,
        List<ItemOrdemEmbutido> itens,
        List<RevisaoOrcamento> historicoRevisoes,
        List<EventoLinhaTempo> linhaDoTempo,
        int versaoSchema,
        Instant abertaEm,
        Instant atualizadaEm,
        Instant concluidaEm) {

    /**
     * Converte um {@link OrdemServicoDocumento} em {@link OrdemServicoResposta}.
     *
     * @param documento documento ODM de origem
     * @return DTO de resposta preenchido
     */
    public static OrdemServicoResposta deDocumento(OrdemServicoDocumento documento) {
        return new OrdemServicoResposta(
                documento.getId(),
                documento.getIdSql(),
                documento.getProtocolo(),
                documento.getStatus(),
                documento.getPrioridade(),
                documento.getCategoria(),
                documento.getTitulo(),
                documento.getProblemaRelatado(),
                documento.getObservacoes(),
                documento.getValorEstimado(),
                documento.getValorTotalPecas(),
                documento.getValorTotalServicos(),
                documento.getValorTotalGeral(),
                documento.getCliente(),
                documento.getAtivo(),
                documento.getTecnico(),
                documento.getFichaTecnica(),
                documento.getLaudoTecnico(),
                documento.getAprovacaoCliente(),
                documento.getItens() != null ? List.copyOf(documento.getItens()) : List.of(),
                documento.getHistoricoRevisoes() != null ? List.copyOf(documento.getHistoricoRevisoes()) : List.of(),
                documento.getLinhaDoTempo() != null ? List.copyOf(documento.getLinhaDoTempo()) : List.of(),
                documento.getVersaoSchema(),
                documento.getAbertaEm(),
                documento.getAtualizadaEm(),
                documento.getConcluidaEm());
    }
}
