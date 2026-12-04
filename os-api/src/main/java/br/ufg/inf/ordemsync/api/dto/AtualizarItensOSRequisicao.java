package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.ItemOrdemEmbutido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Payload validado para atualizacao da lista de itens N:M de uma ordem de servico via
 * {@code PUT /api/v1/ordens-servico/{id}/itens}, disparando recalculo dos totais pre-computados
 * e geracao automatica de um novo snapshot imutavel em {@code historicoRevisoes[]}.
 *
 * @param itens  nova lista completa de itens do orcamento da OS
 * @param motivo motivo opcional para auditoria da revisao de orcamento
 * @param autor  identificacao opcional do responsavel pela alteracao
 */
public record AtualizarItensOSRequisicao(
        @NotNull(message = "A lista de itens do orcamento e obrigatoria.")
        List<@Valid ItemOrdemEmbutido> itens,
        @Size(max = 200, message = "O motivo deve ter no maximo 200 caracteres.")
        String motivo,
        @Size(max = 100, message = "O autor deve ter no maximo 100 caracteres.")
        String autor) {
}
