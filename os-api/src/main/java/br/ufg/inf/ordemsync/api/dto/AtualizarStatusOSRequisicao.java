package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload de entrada para transicao de estado de uma ordem de servico via
 * {@code PATCH /api/v1/ordens-servico/{id}/status}.
 *
 * @param status     proximo status desejado conforme a maquina de estados
 * @param observacao justificativa ou nota opcional para a linha do tempo
 * @param autor      responsavel pela mudanca de status
 */
public record AtualizarStatusOSRequisicao(
        @NotNull(message = "O novo status da ordem de servico e obrigatorio.")
        StatusOrdemServico status,
        @Size(max = 500, message = "A observacao deve ter no maximo 500 caracteres.")
        String observacao,
        @Size(max = 100, message = "O nome do autor deve ter no maximo 100 caracteres.")
        String autor) {
}
