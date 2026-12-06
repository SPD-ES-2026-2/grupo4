package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.CampoTemplate;
import br.ufg.inf.ordemsync.api.modelo.TemplateCategoriaDocumento;

import java.time.Instant;
import java.util.List;

/**
 * Representacao de saida de um template de categoria retornada pela API REST em JSON ou XML.
 *
 * @param id                identificador do documento no MongoDB
 * @param codigoCategoria   codigo unico da categoria
 * @param nomeExibicao      nome amigavel do setor
 * @param descricao         descricao do template
 * @param padraoSistema     indica se o template e um dos 4 padroes iniciais do sistema
 * @param checklistInspecao itens de verificacao de entrada/saida
 * @param camposTecnicos    campos tecnicos sugeridos para a categoria
 * @param criadoEm          instante de criacao em UTC
 * @param atualizadoEm      instante da ultima atualizacao em UTC
 */
public record TemplateCategoriaResposta(
        String id,
        String codigoCategoria,
        String nomeExibicao,
        String descricao,
        boolean padraoSistema,
        List<String> checklistInspecao,
        List<CampoTemplate> camposTecnicos,
        Instant criadoEm,
        Instant atualizadoEm
) {

    /**
     * Converte um {@link TemplateCategoriaDocumento} persistido no MongoDB para DTO de resposta.
     *
     * @param documento entidade ODM de origem
     * @return DTO pronto para serializacao
     */
    public static TemplateCategoriaResposta deDocumento(TemplateCategoriaDocumento documento) {
        return new TemplateCategoriaResposta(
                documento.getId(),
                documento.getCodigoCategoria(),
                documento.getNomeExibicao(),
                documento.getDescricao(),
                documento.isPadraoSistema(),
                documento.getChecklistInspecao(),
                documento.getCamposTecnicos(),
                documento.getCriadoEm(),
                documento.getAtualizadoEm());
    }
}
