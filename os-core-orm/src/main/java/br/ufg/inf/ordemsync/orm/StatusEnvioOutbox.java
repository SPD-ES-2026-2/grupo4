package br.ufg.inf.ordemsync.orm;

/**
 * Estados de processamento de um evento armazenado na tabela de outbox.
 */
public enum StatusEnvioOutbox {
    /** Evento aguardando processamento pelo integrador. */
    PENDENTE,
    /** Evento publicado com sucesso no barramento Redis. */
    ENVIADO,
    /** Evento que excedeu o limite maximo de tentativas de envio. */
    ERRO
}
