package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.ClienteCanonico;

/**
 * Contrato de integracao com a API REST {@code os-api} para envio de alteracoes de clientes ao MongoDB.
 */
public interface DestinoApiCliente {

    /**
     * Cria um cliente na API REST e retorna o identificador gerado no MongoDB.
     *
     * @param cliente dados canonicos do cliente
     * @return ObjectId gerado pelo MongoDB
     */
    String criar(ClienteCanonico cliente);

    /**
     * Atualiza um cliente ja existente na API REST.
     *
     * @param idMongo identificador do documento no MongoDB
     * @param cliente dados canonicos atualizados
     * @return identificador confirmado no MongoDB
     */
    String atualizar(String idMongo, ClienteCanonico cliente);

    /**
     * Remove um cliente existente na API REST.
     *
     * @param idMongo identificador do documento no MongoDB
     */
    void remover(String idMongo);
}
