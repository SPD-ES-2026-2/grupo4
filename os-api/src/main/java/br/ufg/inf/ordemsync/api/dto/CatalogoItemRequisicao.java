package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.TipoCatalogoItem;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Payload de entrada validado para criacao ou atualizacao de um item do catalogo via REST (JSON ou XML).
 *
 * @param idSql               identificador correlacionado no SQLite, quando originado do desktop
 * @param codigo              codigo unico da peca ou servico (ex.: {@code PEC-001}, {@code SRV-010})
 * @param nome                nome descritivo do item
 * @param tipo                tipo do item ({@link TipoCatalogoItem#PECA} ou {@link TipoCatalogoItem#SERVICO})
 * @param unidadeMedida       unidade comercial (ex.: {@code UN}, {@code HR}, {@code KIT})
 * @param valorUnitarioPadrao valor unitario padrao em reais
 * @param estoqueAtual        saldo atual em estoque (maior ou igual a zero)
 */
public record CatalogoItemRequisicao(
        Integer idSql,
        @NotBlank(message = "O codigo do item de catalogo e obrigatorio.")
        @Size(max = 40, message = "O codigo deve ter no maximo 40 caracteres.")
        String codigo,
        @NotBlank(message = "O nome do item de catalogo e obrigatorio.")
        @Size(max = 160, message = "O nome deve ter no maximo 160 caracteres.")
        String nome,
        @NotNull(message = "O tipo do item (PECA ou SERVICO) e obrigatorio.")
        TipoCatalogoItem tipo,
        @NotBlank(message = "A unidade de medida e obrigatoria.")
        @Size(max = 20, message = "A unidade de medida deve ter no maximo 20 caracteres.")
        String unidadeMedida,
        @NotNull(message = "O valor unitario padrao e obrigatorio.")
        @DecimalMin(value = "0.0", message = "O valor unitario padrao nao pode ser negativo.")
        BigDecimal valorUnitarioPadrao,
        @Min(value = 0, message = "O estoque atual nao pode ser negativo.")
        Integer estoqueAtual) {
}
