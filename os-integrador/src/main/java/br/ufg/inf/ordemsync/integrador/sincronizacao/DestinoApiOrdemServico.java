package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.OrdemServicoCanonica;

import java.util.Optional;

/**
 * Contrato de destino HTTP utilizado pelo {@link SincronizadorOsOrmParaOdm} para efetuar
 * upsert e remocao de ordens de servico na {@code os-api}.
 */
public interface DestinoApiOrdemServico {

    /**
     * Cria uma nova ordem de servico na {@code os-api} e retorna o ObjectId gerado pelo MongoDB.
     *
     * @param ordem ordem de servico no formato canonico
     * @return identificador MongoDB gerado
     */
    String criar(OrdemServicoCanonica ordem);

    /**
     * Atualiza uma ordem de servico existente na {@code os-api}.
     *
     * @param idMongo identificador da ordem no MongoDB
     * @param ordem   dados canonicos atualizados
     * @return identificador MongoDB confirmado
     */
    String atualizar(String idMongo, OrdemServicoCanonica ordem);

    /**
     * Consulta o identificador MongoDB de uma ordem a partir do seu protocolo unico,
     * viabilizando upsert idempotente caso o {@code MapeamentoId} ainda nao exista.
     *
     * @param protocolo codigo de protocolo (ex.: {@code OS-2026-0001})
     * @return {@link Optional} contendo o ObjectId encontrado ou vazio se nao existir
     */
    Optional<String> buscarIdPorProtocolo(String protocolo);

    /**
     * Remove uma ordem de servico na {@code os-api}.
     *
     * @param idMongo identificador da ordem no MongoDB
     */
    void remover(String idMongo);
}
