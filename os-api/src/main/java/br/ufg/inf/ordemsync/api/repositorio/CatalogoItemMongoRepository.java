package br.ufg.inf.ordemsync.api.repositorio;

import br.ufg.inf.ordemsync.api.modelo.CatalogoItemDocumento;
import br.ufg.inf.ordemsync.api.modelo.TipoCatalogoItem;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data MongoDB para a colecao {@code catalogo_itens}.
 */
public interface CatalogoItemMongoRepository extends MongoRepository<CatalogoItemDocumento, String> {

    /**
     * Busca um item de catalogo pelo seu codigo unico.
     *
     * @param codigo codigo unico normalizado
     * @return {@link Optional} com o documento encontrado
     */
    Optional<CatalogoItemDocumento> findByCodigo(String codigo);

    /**
     * Verifica se ja existe item cadastrado com o codigo informado.
     *
     * @param codigo codigo unico normalizado
     * @return {@code true} quando ja existe
     */
    boolean existsByCodigo(String codigo);

    /**
     * Lista itens de catalogo filtrados por tipo ordenados alfabeticamente por nome.
     *
     * @param tipo tipo desejado ({@code PECA} ou {@code SERVICO})
     * @return lista ordenada
     */
    List<CatalogoItemDocumento> findByTipoOrderByNomeAsc(TipoCatalogoItem tipo);

    /**
     * Lista todos os itens de catalogo em ordem alfabetica por nome.
     *
     * @return lista completa ordenada
     */
    List<CatalogoItemDocumento> findAllByOrderByNomeAsc();
}
