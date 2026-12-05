package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.ClienteDocumento;

import java.time.Instant;

/**
 * Representacao de saida de um cliente retornada pela API REST em JSON ou XML.
 *
 * @param id           identificador do documento no MongoDB
 * @param idSql        identificador correlacionado no SQLite, quando sincronizado
 * @param nome         nome completo ou razao social
 * @param documento    CPF ou CNPJ unico
 * @param telefone     telefone de contato
 * @param email        endereco de e-mail
 * @param endereco     endereco fisico
 * @param criadoEm     instante de criacao em UTC
 * @param atualizadoEm instante da ultima atualizacao em UTC
 */
public record ClienteResposta(
        String id,
        Integer idSql,
        String nome,
        String documento,
        String telefone,
        String email,
        String endereco,
        Instant criadoEm,
        Instant atualizadoEm
) {

    /**
     * Converte um {@link ClienteDocumento} persistido no MongoDB para DTO de resposta.
     *
     * @param documento entidade ODM de origem
     * @return DTO pronto para serializacao
     */
    public static ClienteResposta deDocumento(ClienteDocumento documento) {
        return new ClienteResposta(
                documento.getId(),
                documento.getIdSql(),
                documento.getNome(),
                documento.getDocumento(),
                documento.getTelefone(),
                documento.getEmail(),
                documento.getEndereco(),
                documento.getCriadoEm(),
                documento.getAtualizadoEm());
    }
}
