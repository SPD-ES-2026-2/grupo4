package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.OrdemServicoCanonica;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;

import java.util.Optional;

/**
 * Consumidor do canal Redis {@value CanaisRedis#CANAL_OS_ORM_PARA_ODM} responsavel por aplicar
 * bloqueio anti-loop SHA-256, resolver correlacoes de IDs de cliente/ativo/tecnico, executar
 * upsert idempotente da ordem de servico na {@code os-api} via {@link DestinoApiOrdemServico}
 * (implementado com {@code HttpClient} Java 21) e gravar o pareamento em {@link MapeamentoId}.
 */
public class SincronizadorOsOrmParaOdm {

    /** Nome logico da entidade sincronizada por este componente. */
    public static final String ENTIDADE_ORDEM_SERVICO = MonitorOutboxService.ENTIDADE_ORDEM_SERVICO;

    private final MapeamentoIdRepositorio mapeamentoRepositorio;
    private final DestinoApiOrdemServico destinoApi;
    private final AntiLoopHashService antiLoopService;

    /**
     * Inicializa o sincronizador ORM para ODM de ordens de servico.
     *
     * @param mapeamentoRepositorio repositorio SQLite da tabela {@code mapeamento_ids}
     * @param destinoApi            cliente HTTP para upsert na {@code os-api}
     * @param antiLoopService       servico de hash SHA-256 e prevencao de eco
     */
    public SincronizadorOsOrmParaOdm(
            MapeamentoIdRepositorio mapeamentoRepositorio,
            DestinoApiOrdemServico destinoApi,
            AntiLoopHashService antiLoopService) {
        this.mapeamentoRepositorio = mapeamentoRepositorio;
        this.destinoApi = destinoApi;
        this.antiLoopService = antiLoopService;
    }

    /**
     * Consome uma mensagem JSON publicada no canal {@value CanaisRedis#CANAL_OS_ORM_PARA_ODM},
     * realiza upsert na {@code os-api} e atualiza {@link MapeamentoId}.
     *
     * @param mensagemJson conteudo JSON de um {@link EventoCrud}
     * @return {@code true} se a sincronizacao foi aplicada na API, {@code false} se bloqueada ou ignorada
     */
    public boolean processarMensagemRecebida(String mensagemJson) {
        EventoCrud evento = EventoCrud.deJson(mensagemJson);
        if (!ENTIDADE_ORDEM_SERVICO.equalsIgnoreCase(evento.getEntidade())) {
            return false;
        }
        if (!EventoCrud.ORIGEM_DESKTOP.equals(evento.getOrigem())) {
            return false;
        }
        if (destinoApi == null) {
            return false;
        }

        OrdemServicoCanonica canonico = OrdemServicoCanonica.deJson(evento.getPayloadJson());
        String hash = (evento.getHashConteudo() != null && !evento.getHashConteudo().isBlank())
                ? evento.getHashConteudo()
                : canonico.calcularHashSha256();

        Optional<MapeamentoId> existente = mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                ENTIDADE_ORDEM_SERVICO, evento.getIdSql());

        if (antiLoopService.deveBloquearEvento(evento, EventoCrud.ORIGEM_API, existente, hash)) {
            return false;
        }

        if (OperacaoOutbox.EXCLUSAO.name().equalsIgnoreCase(evento.getOperacao())) {
            String idMongo = existente.map(MapeamentoId::getIdMongo)
                    .orElseGet(() -> resolverIdMongoRemoto(evento, canonico));
            if (idMongo != null && !idMongo.isBlank()) {
                destinoApi.remover(idMongo);
                mapeamentoRepositorio.registrarOuAtualizar(
                        ENTIDADE_ORDEM_SERVICO, evento.getIdSql(), idMongo, "EXCLUIDO:" + hash);
                antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_API, hash);
                return true;
            }
            return false;
        }

        completarReferenciasMongo(canonico);

        String idMongoExistente = existente.map(MapeamentoId::getIdMongo)
                .orElseGet(() -> resolverIdMongoRemoto(evento, canonico));

        String idMongoConfirmado;
        if (idMongoExistente == null || idMongoExistente.isBlank()) {
            idMongoConfirmado = destinoApi.criar(canonico);
        } else {
            idMongoConfirmado = destinoApi.atualizar(idMongoExistente, canonico);
        }

        mapeamentoRepositorio.registrarOuAtualizar(
                ENTIDADE_ORDEM_SERVICO, evento.getIdSql(), idMongoConfirmado, hash);
        antiLoopService.registrarProcessamento(evento, EventoCrud.ORIGEM_API, hash);
        return true;
    }

    private String resolverIdMongoRemoto(EventoCrud evento, OrdemServicoCanonica canonico) {
        if (evento.getIdMongo() != null && !evento.getIdMongo().isBlank()) {
            return evento.getIdMongo();
        }
        if (canonico.getProtocolo() != null && !canonico.getProtocolo().isBlank()) {
            return destinoApi.buscarIdPorProtocolo(canonico.getProtocolo()).orElse(null);
        }
        return null;
    }

    private void completarReferenciasMongo(OrdemServicoCanonica canonico) {
        if ((canonico.getClienteIdMongo() == null || canonico.getClienteIdMongo().isBlank())
                && canonico.getClienteIdSql() != null) {
            mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                            SincronizadorCliente.ENTIDADE_CLIENTE, canonico.getClienteIdSql())
                    .map(MapeamentoId::getIdMongo)
                    .ifPresent(canonico::setClienteIdMongo);
        }
        if ((canonico.getAtivoIdMongo() == null || canonico.getAtivoIdMongo().isBlank())
                && canonico.getAtivoIdSql() != null) {
            mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                            SincronizadorAtivo.ENTIDADE_ATIVO, canonico.getAtivoIdSql())
                    .map(MapeamentoId::getIdMongo)
                    .ifPresent(canonico::setAtivoIdMongo);
        }
        if ((canonico.getTecnicoIdMongo() == null || canonico.getTecnicoIdMongo().isBlank())
                && canonico.getTecnicoIdSql() != null) {
            mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                            SincronizadorTecnico.ENTIDADE_TECNICO, canonico.getTecnicoIdSql())
                    .map(MapeamentoId::getIdMongo)
                    .ifPresent(canonico::setTecnicoIdMongo);
        }
        if (canonico.getItens() != null) {
            for (OrdemServicoCanonica.ItemOrdemCanonico item : canonico.getItens()) {
                if (item != null
                        && (item.getCatalogoItemIdMongo() == null || item.getCatalogoItemIdMongo().isBlank())
                        && item.getCatalogoItemIdSql() != null) {
                    mapeamentoRepositorio.buscarPorEntidadeEIdSql(
                                    SincronizadorCatalogo.ENTIDADE_CATALOGO, item.getCatalogoItemIdSql())
                            .map(MapeamentoId::getIdMongo)
                            .ifPresent(item::setCatalogoItemIdMongo);
                }
            }
        }
    }
}
