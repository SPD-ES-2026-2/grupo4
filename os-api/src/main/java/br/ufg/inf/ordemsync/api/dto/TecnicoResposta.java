package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.TecnicoDocumento;

import java.time.Instant;

/**
 * Representacao de saida de um tecnico retornada pela API REST em JSON ou XML.
 *
 * @param id                   identificador do documento no MongoDB
 * @param idSql                identificador correlacionado no SQLite
 * @param nome                 nome completo do tecnico
 * @param especialidade        area tecnica principal
 * @param registroProfissional registro profissional unico
 * @param ativo                indica disponibilidade do tecnico
 * @param criadoEm             instante de criacao em UTC
 * @param atualizadoEm         instante da ultima atualizacao em UTC
 */
public record TecnicoResposta(
        String id,
        Integer idSql,
        String nome,
        String especialidade,
        String registroProfissional,
        boolean ativo,
        Instant criadoEm,
        Instant atualizadoEm
) {

    /**
     * Converte um {@link TecnicoDocumento} persistido no MongoDB para DTO de resposta.
     *
     * @param documento entidade ODM de origem
     * @return DTO pronto para serializacao
     */
    public static TecnicoResposta deDocumento(TecnicoDocumento documento) {
        return new TecnicoResposta(
                documento.getId(),
                documento.getIdSql(),
                documento.getNome(),
                documento.getEspecialidade(),
                documento.getRegistroProfissional(),
                documento.isAtivo(),
                documento.getCriadoEm(),
                documento.getAtualizadoEm());
    }
}
