package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.redis.RedisConexao;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Assinante Redis Pub/Sub conectado ao canal reverso {@value CanaisRedis#CANAL_OS_ODM_PARA_ORM}
 * que encaminha eventos de decisao de clientes ao {@link SincronizadorOsOdmParaOrm}.
 */
public class AssinanteOsOdmParaOrmRedis implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(AssinanteOsOdmParaOrmRedis.class);

    private final StatefulRedisPubSubConnection<String, String> conexaoPubSub;
    private final SincronizadorOsOdmParaOrm sincronizador;

    /**
     * Cria o assinante abrindo uma conexao Pub/Sub dedicada no Lettuce.
     *
     * @param redisConexao  gerenciador de conexoes Redis
     * @param sincronizador sincronizador reverso ODM para ORM de ordens de servico
     */
    public AssinanteOsOdmParaOrmRedis(RedisConexao redisConexao, SincronizadorOsOdmParaOrm sincronizador) {
        this.conexaoPubSub = redisConexao.abrirConexaoPubSub();
        this.sincronizador = sincronizador;
    }

    /**
     * Registra o listener e inicia a inscricao no canal {@value CanaisRedis#CANAL_OS_ODM_PARA_ORM}.
     */
    public void iniciarInscricao() {
        conexaoPubSub.addListener(new RedisPubSubAdapter<>() {
            @Override
            public void message(String canal, String mensagem) {
                if (!CanaisRedis.CANAL_OS_ODM_PARA_ORM.equals(canal)) {
                    return;
                }
                try {
                    boolean aplicada = sincronizador.processarMensagemRecebida(mensagem);
                    LOGGER.info("Mensagem reversa recebida em {} (aplicada={})", canal, aplicada);
                } catch (RuntimeException e) {
                    LOGGER.error("Erro ao processar mensagem reversa no canal {}: {}", canal, e.getMessage());
                }
            }
        });
        conexaoPubSub.sync().subscribe(CanaisRedis.CANAL_OS_ODM_PARA_ORM);
        LOGGER.info("Inscrito no canal Redis reverso {}", CanaisRedis.CANAL_OS_ODM_PARA_ORM);
    }

    /**
     * Cancela a inscricao e encerra a conexao Pub/Sub.
     */
    @Override
    public void close() {
        conexaoPubSub.close();
    }
}
