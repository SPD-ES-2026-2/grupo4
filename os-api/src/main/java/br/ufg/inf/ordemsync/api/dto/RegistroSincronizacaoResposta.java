package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.RegistroSincronizacaoDocumento;

import java.time.Instant;

/**
 * Representacao REST de um evento de telemetria de sincronizacao retornado por
 * {@code /api/v1/sincronizacoes} em JSON ou XML.
 *
 * @param id           ObjectId no MongoDB
 * @param entidade     entidade sincronizada
 * @param direcao      direcao da sincronizacao ({@code ORM_PARA_ODM} ou {@code ODM_PARA_ORM})
 * @param idSql        chave primaria no SQLite
 * @param idMongo      ObjectId correlacionado no MongoDB
 * @param operacao     operacao CRUD executada
 * @param status       resultado ({@code SUCESSO}, {@code BLOQUEADO_ANTILOOP} ou {@code ERRO})
 * @param hashConteudo hash SHA-256 anti-loop
 * @param latenciaMs   latencia medida em milissegundos
 * @param canalRedis   canal Redis Pub/Sub
 * @param detalhes     detalhes adicionais de diagnostico
 * @param registradoEm instante UTC da gravacao do registro
 */
public record RegistroSincronizacaoResposta(
        String id,
        String entidade,
        String direcao,
        Integer idSql,
        String idMongo,
        String operacao,
        String status,
        String hashConteudo,
        long latenciaMs,
        String canalRedis,
        String detalhes,
        Instant registradoEm) {

    /**
     * Converte um {@link RegistroSincronizacaoDocumento} em {@link RegistroSincronizacaoResposta}.
     *
     * @param documento documento ODM de telemetria
     * @return DTO de resposta
     */
    public static RegistroSincronizacaoResposta deDocumento(RegistroSincronizacaoDocumento documento) {
        return new RegistroSincronizacaoResposta(
                documento.getId(),
                documento.getEntidade(),
                documento.getDirecao(),
                documento.getIdSql(),
                documento.getIdMongo(),
                documento.getOperacao(),
                documento.getStatus(),
                documento.getHashConteudo(),
                documento.getLatenciaMs(),
                documento.getCanalRedis(),
                documento.getDetalhes(),
                documento.getRegistradoEm());
    }
}
