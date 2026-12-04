package br.ufg.inf.ordemsync.api.repositorio;

import br.ufg.inf.ordemsync.api.modelo.RegistroSincronizacaoDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * Repositorio Spring Data MongoDB para a colecao de telemetria {@code registros_sincronizacao}.
 */
public interface RegistroSincronizacaoMongoRepository
        extends MongoRepository<RegistroSincronizacaoDocumento, String> {

    /**
     * Lista os 100 registros de sincronizacao mais recentes ordenados de forma decrescente por data.
     *
     * @return lista dos registros recentes
     */
    List<RegistroSincronizacaoDocumento> findTop100ByOrderByRegistradoEmDesc();

    /**
     * Lista registros de sincronizacao filtrados pela direcao ({@code ORM_PARA_ODM} ou {@code ODM_PARA_ORM}).
     *
     * @param direcao direcao da sincronizacao
     * @return lista ordenada do mais recente para o mais antigo
     */
    List<RegistroSincronizacaoDocumento> findByDirecaoOrderByRegistradoEmDesc(String direcao);

    /**
     * Lista registros de sincronizacao filtrados pelo nome logico da entidade.
     *
     * @param entidade nome da entidade (ex.: {@code ORDEM_SERVICO})
     * @return lista ordenada do mais recente para o mais antigo
     */
    List<RegistroSincronizacaoDocumento> findByEntidadeOrderByRegistradoEmDesc(String entidade);
}
