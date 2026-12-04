package br.ufg.inf.ordemsync.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload de entrada para criacao ou atualizacao de clientes na API REST (JSON ou XML).
 *
 * @param idSql     identificador numerico opcional vindo da sincronizacao com o SQLite
 * @param nome      nome completo ou razao social do cliente
 * @param documento CPF ou CNPJ unico do cliente
 * @param telefone  telefone de contato
 * @param email     endereco de e-mail valido
 * @param endereco  endereco residencial ou comercial
 */
public record ClienteRequisicao(
        Integer idSql,
        @NotBlank(message = "O nome do cliente e obrigatorio.")
        @Size(max = 150, message = "O nome deve ter no maximo 150 caracteres.")
        String nome,
        @NotBlank(message = "O documento (CPF/CNPJ) e obrigatorio.")
        @Size(max = 30, message = "O documento deve ter no maximo 30 caracteres.")
        String documento,
        @Size(max = 30, message = "O telefone deve ter no maximo 30 caracteres.")
        String telefone,
        @Email(message = "Informe um endereco de e-mail valido.")
        @Size(max = 150, message = "O e-mail deve ter no maximo 150 caracteres.")
        String email,
        @Size(max = 250, message = "O endereco deve ter no maximo 250 caracteres.")
        String endereco
) {
}
