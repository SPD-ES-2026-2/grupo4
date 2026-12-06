package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.FichaTecnicaBase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload de entrada para atualizacao parcial da ficha tecnica polimorfica de uma ordem de servico
 * via {@code PATCH /api/v1/ordens-servico/{id}/ficha-tecnica}.
 *
 * @param fichaTecnica nova ficha tecnica polimorfica validada
 * @param categoria    codigo opcional da categoria associada a ficha
 * @param autor        nome do usuario ou tecnico que efetuou a alteracao
 */
public record AtualizarFichaTecnicaRequisicao(
        @NotNull(message = "A ficha tecnica e obrigatoria.")
        @Valid
        FichaTecnicaBase fichaTecnica,
        @Size(max = 60, message = "A categoria deve ter no maximo 60 caracteres.")
        String categoria,
        @Size(max = 100, message = "O nome do autor deve ter no maximo 100 caracteres.")
        String autor) {
}
