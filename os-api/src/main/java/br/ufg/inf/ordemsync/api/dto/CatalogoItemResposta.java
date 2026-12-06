package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.CatalogoItemDocumento;
import br.ufg.inf.ordemsync.api.modelo.TipoCatalogoItem;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Representacao REST de um item do catalogo de pecas e servicos retornada em JSON ou XML.
 *
 * @param id                  ObjectId hexadecimal no MongoDB
 * @param idSql               identificador correlacionado no SQLite
 * @param codigo              codigo unico do item
 * @param nome                nome descritivo da peca ou servico
 * @param tipo                classificacao {@code PECA} ou {@code SERVICO}
 * @param unidadeMedida       unidade comercial ({@code UN}, {@code HR}, etc.)
 * @param valorUnitarioPadrao preco unitario padrao em reais
 * @param estoqueAtual        saldo atual em estoque
 * @param criadoEm            instante de criacao em UTC
 * @param atualizadoEm        instante da ultima atualizacao em UTC
 */
public record CatalogoItemResposta(
        String id,
        Integer idSql,
        String codigo,
        String nome,
        TipoCatalogoItem tipo,
        String unidadeMedida,
        BigDecimal valorUnitarioPadrao,
        Integer estoqueAtual,
        Instant criadoEm,
        Instant atualizadoEm) {

    /**
     * Converte um {@link CatalogoItemDocumento} em {@link CatalogoItemResposta}.
     *
     * @param documento documento ODM de origem
     * @return DTO de resposta preenchido
     */
    public static CatalogoItemResposta deDocumento(CatalogoItemDocumento documento) {
        return new CatalogoItemResposta(
                documento.getId(),
                documento.getIdSql(),
                documento.getCodigo(),
                documento.getNome(),
                documento.getTipo(),
                documento.getUnidadeMedida(),
                documento.getValorUnitarioPadrao(),
                documento.getEstoqueAtual(),
                documento.getCriadoEm(),
                documento.getAtualizadoEm());
    }
}
