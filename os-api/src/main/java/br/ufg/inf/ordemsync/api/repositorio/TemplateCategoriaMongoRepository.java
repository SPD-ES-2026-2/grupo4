package br.ufg.inf.ordemsync.api.repositorio;

import br.ufg.inf.ordemsync.api.modelo.TemplateCategoriaDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data MongoDB para a colecao {@code templates_categoria}.
 */
public interface TemplateCategoriaMongoRepository extends MongoRepository<TemplateCategoriaDocumento, String> {

    /**
     * Busca um template pelo codigo unico da categoria.
     *
     * @param codigoCategoria codigo em maiusculas da categoria
     * @return {@link Optional} contendo o template encontrado ou vazio
     */
    Optional<TemplateCategoriaDocumento> findByCodigoCategoria(String codigoCategoria);

    /**
     * Verifica se ja existe um template cadastrado para o codigo informado.
     *
     * @param codigoCategoria codigo da categoria
     * @return {@code true} se ja existir
     */
    boolean existsByCodigoCategoria(String codigoCategoria);

    /**
     * Lista todos os templates ordenados alfabeticamente pelo nome de exibicao.
     *
     * @return lista ordenada de templates
     */
    List<TemplateCategoriaDocumento> findAllByOrderByNomeExibicaoAsc();
}
