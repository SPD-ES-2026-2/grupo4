package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.TecnicoCanonico;

/**
 * Contrato para envio de operacoes CRUD de tecnicos do integrador para a API REST {@code os-api}.
 */
public interface DestinoApiTecnico {

    /**
     * Cria um tecnico na API REST e retorna o identificador gerado no MongoDB.
     *
     * @param tecnico tecnico em formato canonico
     * @return identificador MongoDB atribuido
     */
    String criar(TecnicoCanonico tecnico);

    /**
     * Atualiza um tecnico existente na API REST.
     *
     * @param idMongo identificador do tecnico no MongoDB
     * @param tecnico dados canonicos atualizados
     * @return identificador confirmado no MongoDB
     */
    String atualizar(String idMongo, TecnicoCanonico tecnico);

    /**
     * Remove um tecnico existente na API REST.
     *
     * @param idMongo identificador do tecnico no MongoDB
     */
    void remover(String idMongo);
}
