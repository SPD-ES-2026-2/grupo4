package br.ufg.inf.ordemsync.integrador.sincronizacao;

/**
 * Contrato para envio de eventos de telemetria de sincronizacao entre ORM e ODM
 * ao endpoint {@code POST /api/v1/sincronizacoes} da {@code os-api}.
 */
public interface DestinoTelemetriaSincronizacao {

    /**
     * Dados estruturados de um evento de telemetria reportado pelo integrador.
     *
     * @param entidade     nome logico da entidade sincronizada
     * @param direcao      direcao da sincronizacao ({@code ORM_PARA_ODM} ou {@code ODM_PARA_ORM})
     * @param idSql        chave primaria no SQLite
     * @param idMongo      ObjectId no MongoDB
     * @param operacao     operacao CRUD ({@code CRIACAO}, {@code ATUALIZACAO} ou {@code EXCLUSAO})
     * @param status       resultado ({@code SUCESSO}, {@code BLOQUEADO_ANTILOOP} ou {@code ERRO})
     * @param hashConteudo hash SHA-256 utilizado na protecao anti-loop
     * @param latenciaMs   latencia medida em milissegundos
     * @param canalRedis   canal Pub/Sub utilizado
     * @param detalhes     detalhes adicionais de diagnostico
     */
    record RegistroTelemetria(
            String entidade,
            String direcao,
            Integer idSql,
            String idMongo,
            String operacao,
            String status,
            String hashConteudo,
            long latenciaMs,
            String canalRedis,
            String detalhes) {
    }

    /**
     * Reporta um registro de telemetria para exibicao no monitor ao vivo de sincronizacao.
     *
     * @param registro dados de telemetria medidos pelo integrador
     */
    void registrar(RegistroTelemetria registro);
}
