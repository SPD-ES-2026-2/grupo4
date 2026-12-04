package br.ufg.inf.ordemsync.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload de requisicao para {@code POST /api/v1/sincronizacoes}, utilizado pelo
 * {@code os-integrador} para reportar telemetria de eventos sincronizados via Redis Pub/Sub.
 *
 * @param entidade     nome logico da entidade sincronizada (ex.: {@code ORDEM_SERVICO})
 * @param direcao      direcao da sincronizacao ({@code ORM_PARA_ODM} ou {@code ODM_PARA_ORM})
 * @param idSql        chave primaria no SQLite, quando aplicavel
 * @param idMongo      ObjectId no MongoDB, quando aplicavel
 * @param operacao     operacao CRUD ({@code CRIACAO}, {@code ATUALIZACAO} ou {@code EXCLUSAO})
 * @param status       status da sincronizacao ({@code SUCESSO}, {@code BLOQUEADO_ANTILOOP} ou {@code ERRO})
 * @param hashConteudo hash SHA-256 utilizado no mecanismo anti-loop
 * @param latenciaMs   latencia medida em milissegundos
 * @param canalRedis   canal Redis Pub/Sub de origem/destino
 * @param detalhes     mensagem complementar opcional
 */
public record RegistroSincronizacaoRequisicao(
        @NotBlank(message = "A entidade sincronizada e obrigatoria.")
        @Size(max = 60, message = "A entidade deve ter no maximo 60 caracteres.")
        String entidade,
        @NotBlank(message = "A direcao da sincronizacao e obrigatoria.")
        @Size(max = 40, message = "A direcao deve ter no maximo 40 caracteres.")
        String direcao,
        Integer idSql,
        @Size(max = 80, message = "O idMongo deve ter no maximo 80 caracteres.")
        String idMongo,
        @NotBlank(message = "A operacao de sincronizacao e obrigatoria.")
        @Size(max = 40, message = "A operacao deve ter no maximo 40 caracteres.")
        String operacao,
        @NotBlank(message = "O status da sincronizacao e obrigatorio.")
        @Size(max = 40, message = "O status deve ter no maximo 40 caracteres.")
        String status,
        @Size(max = 128, message = "O hash anti-loop deve ter no maximo 128 caracteres.")
        String hashConteudo,
        @Min(value = 0, message = "A latencia em milissegundos nao pode ser negativa.")
        long latenciaMs,
        @Size(max = 120, message = "O canal Redis deve ter no maximo 120 caracteres.")
        String canalRedis,
        @Size(max = 500, message = "Os detalhes devem ter no maximo 500 caracteres.")
        String detalhes) {
}
