package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.modelo.AprovacaoCliente;
import br.ufg.inf.ordemsync.api.modelo.OrdemServicoDocumento;

/**
 * Contrato de publicacao de eventos reversos (sentido ODM para ORM) emitidos pela
 * {@code os-api} quando decisoes de clientes ocorrem no portal web.
 */
public interface PublicadorEventoReverso {

    /**
     * Publica um evento de decisao do cliente no canal reverso do barramento Redis
     * ({@code ordemsync:os:odm-para-orm}) para sincronizacao com o SQLite local do desktop.
     *
     * @param documento ordem de servico ja atualizada no MongoDB
     * @param aprovacao decisao formal registrada pelo cliente
     */
    void publicarAprovacaoCliente(OrdemServicoDocumento documento, AprovacaoCliente aprovacao);
}
