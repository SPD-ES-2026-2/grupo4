package br.ufg.inf.ordemsync.api.repositorio;

import br.ufg.inf.ordemsync.api.modelo.AtivoDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data MongoDB para a colecao {@code ativos}.
 */
public interface AtivoMongoRepository extends MongoRepository<AtivoDocumento, String> {

    /**
     * Localiza um ativo pelo identificador unico (numero de serie, placa ou patrimonio).
     *
     * @param identificadorUnico identificador unico do ativo
     * @return {@link Optional} contendo o ativo encontrado ou vazio
     */
    Optional<AtivoDocumento> findByIdentificadorUnico(String identificadorUnico);

    /**
     * Verifica se ja existe ativo com o identificador unico informado.
     *
     * @param identificadorUnico identificador unico
     * @return {@code true} se ja estiver em uso
     */
    boolean existsByIdentificadorUnico(String identificadorUnico);

    /**
     * Localiza um ativo pelo identificador correlacionado no SQLite.
     *
     * @param idSql chave primaria SQLite
     * @return {@link Optional} contendo o ativo encontrado ou vazio
     */
    Optional<AtivoDocumento> findByIdSql(Integer idSql);

    /**
     * Lista todos os ativos vinculados a um cliente especifico no MongoDB.
     *
     * @param clienteId identificador do cliente no MongoDB
     * @return lista de ativos do cliente ordenada por modelo
     */
    List<AtivoDocumento> findByClienteIdOrderByModeloAsc(String clienteId);

    /**
     * Lista todos os ativos de uma categoria especifica.
     *
     * @param categoria codigo da categoria
     * @return lista de ativos ordenada por modelo
     */
    List<AtivoDocumento> findByCategoriaOrderByModeloAsc(String categoria);

    /**
     * Lista todos os ativos ordenados por marca e modelo.
     *
     * @return lista completa de ativos ordenada
     */
    List<AtivoDocumento> findAllByOrderByMarcaAscModeloAsc();
}
