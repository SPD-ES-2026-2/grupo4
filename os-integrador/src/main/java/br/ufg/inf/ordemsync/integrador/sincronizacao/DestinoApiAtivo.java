package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.AtivoCanonico;

/**
 * Contrato para envio de operacoes CRUD de ativos do integrador para a API REST {@code os-api}.
 */
public interface DestinoApiAtivo {

    /**
     * Cria um ativo na API REST e retorna o identificador gerado no MongoDB.
     *
     * @param ativo ativo em formato canonico
     * @return identificador MongoDB atribuido
     */
    String criar(AtivoCanonico ativo);

    /**
     * Atualiza um ativo existente na API REST.
     *
     * @param idMongo identificador do ativo no MongoDB
     * @param ativo   dados canonicos atualizados
     * @return identificador confirmado no MongoDB
     */
    String atualizar(String idMongo, AtivoCanonico ativo);

    /**
     * Remove um ativo existente na API REST.
     *
     * @param idMongo identificador do ativo no MongoDB
     */
    void remover(String idMongo);
}
