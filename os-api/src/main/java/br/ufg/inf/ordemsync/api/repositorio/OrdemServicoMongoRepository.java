package br.ufg.inf.ordemsync.api.repositorio;

import br.ufg.inf.ordemsync.api.modelo.OrdemServicoDocumento;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data MongoDB para a colecao {@code ordens_servico}.
 */
public interface OrdemServicoMongoRepository extends MongoRepository<OrdemServicoDocumento, String> {

    /**
     * Localiza uma ordem de servico pelo codigo de protocolo unico.
     *
     * @param protocolo codigo de protocolo (ex.: {@code OS-2026-0001})
     * @return {@link Optional} contendo o documento encontrado
     */
    Optional<OrdemServicoDocumento> findByProtocolo(String protocolo);

    /**
     * Localiza uma ordem de servico pelo identificador correlacionado no SQLite.
     *
     * @param idSql chave primaria da ordem no SQLite
     * @return {@link Optional} contendo o documento encontrado
     */
    Optional<OrdemServicoDocumento> findByIdSql(Integer idSql);

    /**
     * Verifica se ja existe uma ordem com o protocolo informado.
     *
     * @param protocolo codigo de protocolo
     * @return {@code true} caso o protocolo ja esteja em uso
     */
    boolean existsByProtocolo(String protocolo);

    /**
     * Lista ordens cujo protocolo inicia com um prefixo especifico (ex.: {@code OS-2026-}).
     *
     * @param prefixo prefixo de protocolo
     * @return lista de ordens correspondentes
     */
    List<OrdemServicoDocumento> findByProtocoloStartingWith(String prefixo);

    /**
     * Lista ordens filtradas por status ordenadas da mais recente para a mais antiga.
     *
     * @param status status desejado
     * @return lista de ordens
     */
    List<OrdemServicoDocumento> findByStatusOrderByAbertaEmDesc(StatusOrdemServico status);

    /**
     * Lista ordens filtradas por categoria ordenadas da mais recente para a mais antiga.
     *
     * @param categoria codigo da categoria
     * @return lista de ordens
     */
    List<OrdemServicoDocumento> findByCategoriaOrderByAbertaEmDesc(String categoria);

    /**
     * Lista todas as ordens ordenadas pela data de abertura em ordem decrescente.
     *
     * @return lista completa de ordens
     */
    List<OrdemServicoDocumento> findAllByOrderByAbertaEmDesc();
}
