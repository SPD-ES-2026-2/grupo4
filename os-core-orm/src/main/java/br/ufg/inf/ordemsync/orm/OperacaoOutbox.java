package br.ufg.inf.ordemsync.orm;

/**
 * Tipos de operacao de escrita registrados na tabela de outbox para sincronizacao assincrona.
 */
public enum OperacaoOutbox {
    /** Insercao de um novo registro. */
    CRIACAO,
    /** Alteracao de um registro ja existente. */
    ATUALIZACAO,
    /** Remocao de um registro existente. */
    EXCLUSAO
}
