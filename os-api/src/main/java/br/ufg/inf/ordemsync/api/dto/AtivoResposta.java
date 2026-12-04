package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.AtivoDocumento;
import br.ufg.inf.ordemsync.api.modelo.FichaTecnicaBase;

import java.time.Instant;

/**
 * Representacao de saida de um ativo retornada pela API REST em JSON ou XML.
 *
 * @param id                 identificador do documento no MongoDB
 * @param idSql              identificador correlacionado no SQLite
 * @param clienteId          identificador do cliente proprietario no MongoDB
 * @param clienteIdSql       identificador do cliente proprietario no SQLite
 * @param categoria          codigo da categoria do ativo
 * @param identificadorUnico numero de serie, placa ou patrimonio unico
 * @param marca              marca ou fabricante
 * @param modelo             modelo do ativo
 * @param descricaoResumida  descricao resumida
 * @param fichaTecnica       ficha tecnica polimorfica embutida
 * @param criadoEm           instante de criacao em UTC
 * @param atualizadoEm       instante da ultima atualizacao em UTC
 */
public record AtivoResposta(
        String id,
        Integer idSql,
        String clienteId,
        Integer clienteIdSql,
        String categoria,
        String identificadorUnico,
        String marca,
        String modelo,
        String descricaoResumida,
        FichaTecnicaBase fichaTecnica,
        Instant criadoEm,
        Instant atualizadoEm
) {

    /**
     * Converte um {@link AtivoDocumento} persistido no MongoDB para DTO de resposta.
     *
     * @param documento entidade ODM de origem
     * @return DTO pronto para serializacao
     */
    public static AtivoResposta deDocumento(AtivoDocumento documento) {
        return new AtivoResposta(
                documento.getId(),
                documento.getIdSql(),
                documento.getClienteId(),
                documento.getClienteIdSql(),
                documento.getCategoria(),
                documento.getIdentificadorUnico(),
                documento.getMarca(),
                documento.getModelo(),
                documento.getDescricaoResumida(),
                documento.getFichaTecnica(),
                documento.getCriadoEm(),
                documento.getAtualizadoEm());
    }
}
