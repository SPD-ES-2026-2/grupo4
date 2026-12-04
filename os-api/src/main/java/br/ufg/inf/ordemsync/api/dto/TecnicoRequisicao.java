package br.ufg.inf.ordemsync.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload de entrada para criacao ou atualizacao de tecnicos na API REST (JSON ou XML).
 *
 * @param idSql                identificador numerico opcional vindo do SQLite
 * @param nome                 nome completo do tecnico
 * @param especialidade        especialidade tecnica principal
 * @param registroProfissional numero de registro profissional unico (CREA, CFT ou matricula)
 * @param ativo                indica se o tecnico esta disponivel para novas atribuicoes (padrao {@code true})
 */
public record TecnicoRequisicao(
        Integer idSql,
        @NotBlank(message = "O nome do tecnico e obrigatorio.")
        @Size(max = 150, message = "O nome do tecnico deve ter no maximo 150 caracteres.")
        String nome,
        @NotBlank(message = "A especialidade do tecnico e obrigatoria.")
        @Size(max = 120, message = "A especialidade deve ter no maximo 120 caracteres.")
        String especialidade,
        @NotBlank(message = "O registro profissional do tecnico e obrigatorio.")
        @Size(max = 60, message = "O registro profissional deve ter no maximo 60 caracteres.")
        String registroProfissional,
        Boolean ativo
) {
}
