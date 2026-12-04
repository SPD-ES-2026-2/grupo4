package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.FichaTecnicaBase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload de entrada para criacao ou atualizacao de ativos na API REST (JSON ou XML),
 * suportando ficha tecnica polimorfica conforme a categoria do ativo.
 *
 * @param idSql              identificador numerico opcional vindo do SQLite
 * @param clienteId          identificador do cliente proprietario no MongoDB
 * @param clienteIdSql       identificador numerico opcional do cliente no SQLite
 * @param categoria          codigo da categoria (ex.: {@code ELETRONICO}, {@code VEICULO} ou customizada)
 * @param identificadorUnico numero de serie, placa ou codigo patrimonial unico
 * @param marca              marca ou fabricante do ativo
 * @param modelo             modelo comercial ou tecnico do ativo
 * @param descricaoResumida  descricao resumida opcional
 * @param fichaTecnica       ficha tecnica polimorfica opcional (subclasse de {@link FichaTecnicaBase})
 */
public record AtivoRequisicao(
        Integer idSql,
        @NotBlank(message = "O identificador do cliente proprietario e obrigatorio.")
        String clienteId,
        Integer clienteIdSql,
        @NotBlank(message = "A categoria do ativo e obrigatoria.")
        @Size(max = 60, message = "A categoria deve ter no maximo 60 caracteres.")
        String categoria,
        @NotBlank(message = "O identificador unico do ativo e obrigatorio.")
        @Size(max = 80, message = "O identificador unico deve ter no maximo 80 caracteres.")
        String identificadorUnico,
        @NotBlank(message = "A marca do ativo e obrigatoria.")
        @Size(max = 100, message = "A marca deve ter no maximo 100 caracteres.")
        String marca,
        @NotBlank(message = "O modelo do ativo e obrigatorio.")
        @Size(max = 120, message = "O modelo deve ter no maximo 120 caracteres.")
        String modelo,
        @Size(max = 300, message = "A descricao resumida deve ter no maximo 300 caracteres.")
        String descricaoResumida,
        @Valid
        FichaTecnicaBase fichaTecnica
) {
}
