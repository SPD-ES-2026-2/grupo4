package br.ufg.inf.ordemsync.api.repositorio;

import br.ufg.inf.ordemsync.api.modelo.ClienteDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data MongoDB para a colecao de clientes.
 */
public interface ClienteMongoRepository extends MongoRepository<ClienteDocumento, String> {

    /**
     * Busca um cliente pelo numero de documento (CPF ou CNPJ).
     *
     * @param documento documento exato do cliente
     * @return {@link Optional} com o cliente encontrado ou vazio
     */
    Optional<ClienteDocumento> findByDocumento(String documento);

    /**
     * Busca um cliente pelo identificador numerico correlacionado no SQLite.
     *
     * @param idSql identificador no banco relacional local
     * @return {@link Optional} com o cliente encontrado ou vazio
     */
    Optional<ClienteDocumento> findByIdSql(Integer idSql);

    /**
     * Verifica se ja existe documento cadastrado para algum cliente.
     *
     * @param documento CPF ou CNPJ a verificar
     * @return {@code true} se ja houver registro com o documento informado
     */
    boolean existsByDocumento(String documento);

    /**
     * Pesquisa clientes cujo nome contenha o trecho informado, sem diferenciar caixa.
     *
     * @param nome trecho do nome pesquisado
     * @return lista ordenada alfabeticamente por nome
     */
    List<ClienteDocumento> findByNomeContainingIgnoreCaseOrderByNomeAsc(String nome);

    /**
     * Lista todos os clientes ordenados alfabeticamente por nome.
     *
     * @return lista completa ordenada
     */
    List<ClienteDocumento> findAllByOrderByNomeAsc();
}
