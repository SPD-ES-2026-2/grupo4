package br.ufg.inf.ordemsync.api.repositorio;

import br.ufg.inf.ordemsync.api.modelo.TecnicoDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data MongoDB para a colecao {@code tecnicos}.
 */
public interface TecnicoMongoRepository extends MongoRepository<TecnicoDocumento, String> {

    /**
     * Localiza um tecnico pelo numero de registro profissional unico.
     *
     * @param registroProfissional registro profissional exato
     * @return {@link Optional} contendo o tecnico encontrado ou vazio
     */
    Optional<TecnicoDocumento> findByRegistroProfissional(String registroProfissional);

    /**
     * Verifica se ja existe tecnico cadastrado com o registro profissional informado.
     *
     * @param registroProfissional registro profissional
     * @return {@code true} se ja estiver em uso
     */
    boolean existsByRegistroProfissional(String registroProfissional);

    /**
     * Localiza um tecnico pelo identificador correlacionado no SQLite.
     *
     * @param idSql chave primaria SQLite
     * @return {@link Optional} contendo o tecnico encontrado ou vazio
     */
    Optional<TecnicoDocumento> findByIdSql(Integer idSql);

    /**
     * Lista tecnicos ativos ordenados alfabeticamente por nome.
     *
     * @return lista de tecnicos ativos
     */
    List<TecnicoDocumento> findByAtivoTrueOrderByNomeAsc();

    /**
     * Pesquisa tecnicos cujo nome contenha o trecho informado (sem diferenciar maiusculas/minusculas).
     *
     * @param nome trecho do nome
     * @return lista ordenada por nome
     */
    List<TecnicoDocumento> findByNomeContainingIgnoreCaseOrderByNomeAsc(String nome);

    /**
     * Lista todos os tecnicos ordenados alfabeticamente por nome.
     *
     * @return lista ordenada de tecnicos
     */
    List<TecnicoDocumento> findAllByOrderByNomeAsc();
}
