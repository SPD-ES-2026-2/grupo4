package br.ufg.inf.ordemsync.integrador.redis;

/**
 * Contrato para publicacao de mensagens serializadas em um canal de mensageria.
 */
@FunctionalInterface
public interface PublicadorEventos {

    /**
     * Publica uma mensagem em formato JSON no canal especificado.
     *
     * @param canal        nome do canal de destino (ex.: {@code ordemsync:clientes})
     * @param mensagemJson conteudo JSON da mensagem
     */
    void publicar(String canal, String mensagemJson);
}
