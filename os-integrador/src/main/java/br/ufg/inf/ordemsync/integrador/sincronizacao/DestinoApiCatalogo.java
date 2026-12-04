package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.CatalogoCanonico;

import java.util.Optional;

/**
 * Contrato de integracao HTTP para propagar operacoes de catalogo para a {@code os-api}.
 */
public interface DestinoApiCatalogo {

    /**
     * Cria um item de catalogo na API REST e retorna o ObjectId gerado no MongoDB.
     *
     * @param item item canonico
     * @return identificador MongoDB
     */
    String criar(CatalogoCanonico item);

    /**
     * Atualiza um item de catalogo existente na API REST.
     *
     * @param idMongo identificador no MongoDB
     * @param item    dados atualizados
     * @return identificador confirmado
     */
    String atualizar(String idMongo, CatalogoCanonico item);

    /**
     * Consulta o ObjectId de um item de catalogo pelo codigo unico.
     *
     * @param codigo codigo unico do item
     * @return {@link Optional} com o ID MongoDB encontrado
     */
    Optional<String> buscarIdPorCodigo(String codigo);

    /**
     * Remove um item de catalogo na API REST pelo identificador no MongoDB.
     *
     * @param idMongo identificador no MongoDB
     */
    void remover(String idMongo);
}
