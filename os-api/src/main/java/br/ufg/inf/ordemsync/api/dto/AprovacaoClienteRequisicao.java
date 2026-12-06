package br.ufg.inf.ordemsync.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload de requisicao para {@code PATCH /api/v1/ordens-servico/{id}/aprovacao-cliente},
 * transportando a decisao do cliente sobre o orcamento da ordem de servico.
 *
 * @param aprovado    {@code true} para aprovar o orcamento; {@code false} para solicitar revisao
 * @param comentario  comentario opcional do cliente justificando a aprovacao ou revisao
 * @param nomeCliente nome opcional do cliente ou responsavel que registrou a decisao
 */
public record AprovacaoClienteRequisicao(
        @NotNull(message = "Informe se o orcamento foi aprovado ou se solicita revisao.")
        Boolean aprovado,
        @Size(max = 1000, message = "O comentario deve ter no maximo 1000 caracteres.")
        String comentario,
        @Size(max = 120, message = "O nome do cliente deve ter no maximo 120 caracteres.")
        String nomeCliente) {
}
