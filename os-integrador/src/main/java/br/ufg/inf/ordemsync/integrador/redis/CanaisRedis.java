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

    /** Canal dedicado a sincronizacao de eventos CRUD do catalogo de pecas e servicos. */
    public static final String CANAL_CATALOGO = "ordemsync:catalogo";

    /** Canal dedicado a sincronizacao de ordens de servico do SQLite (ORM) para o MongoDB (ODM). */
    public static final String CANAL_OS_ORM_PARA_ODM = "ordemsync:os:orm-para-odm";

    /** Canal dedicado a sincronizacao reversa de decisoes de clientes do MongoDB (ODM) para o SQLite (ORM). */
    public static final String CANAL_OS_ODM_PARA_ORM = "ordemsync:os:odm-para-orm";

    private CanaisRedis() {
    }
}
