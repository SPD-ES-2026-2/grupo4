package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.CampoTemplate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Payload de entrada para criacao de um novo template de categoria/setor na colecao {@code templates_categoria}.
 *
 * @param codigoCategoria   codigo identificador unico em letras maiusculas, numeros e sublinhado
 * @param nomeExibicao      nome amigavel exibido nas telas
 * @param descricao         descricao resumida do setor ou categoria
 * @param checklistInspecao lista de verificacoes padrao de entrada/saida
 * @param camposTecnicos    lista de campos tecnicos recomendados para a ficha
 */
public record TemplateCategoriaRequisicao(
        @NotBlank(message = "O codigo da categoria e obrigatorio.")
        @Size(max = 60, message = "O codigo da categoria deve ter no maximo 60 caracteres.")
        @Pattern(
                regexp = "^[A-Z0-9_]+$",
                message = "O codigo da categoria deve conter apenas letras maiusculas, numeros e sublinhado.")
        String codigoCategoria,
        @NotBlank(message = "O nome de exibicao do template e obrigatorio.")
        @Size(max = 120, message = "O nome de exibicao deve ter no maximo 120 caracteres.")
        String nomeExibicao,
        @Size(max = 300, message = "A descricao deve ter no maximo 300 caracteres.")
        String descricao,
        List<@NotBlank(message = "Item do checklist nao pode ser vazio.") String> checklistInspecao,
        List<@Valid CampoTemplate> camposTecnicos
) {
}
