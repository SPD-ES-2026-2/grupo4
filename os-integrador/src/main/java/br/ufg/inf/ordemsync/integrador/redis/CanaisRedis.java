package br.ufg.inf.ordemsync.integrador.redis;

/**
 * Constantes dos canais Pub/Sub utilizados pelo barramento Redis do OrdemSync.
 */
public final class CanaisRedis {

    /** Canal dedicado a sincronizacao de eventos CRUD da entidade Cliente. */
    public static final String CANAL_CLIENTES = "ordemsync:clientes";

    /** Canal dedicado a sincronizacao de eventos CRUD da entidade Ativo. */
    public static final String CANAL_ATIVOS = "ordemsync:ativos";

    /** Canal dedicado a sincronizacao de eventos CRUD da entidade Tecnico. */
    public static final String CANAL_TECNICOS = "ordemsync:tecnicos";

    private CanaisRedis() {
    }
}
