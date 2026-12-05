package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.redis.RedisConexao;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Assinante Redis Pub/Sub conectado ao canal {@value CanaisRedis#CANAL_CATALOGO}
 * que encaminha cada evento de catalogo recebido ao {@link SincronizadorCatalogo}.
 */
public class AssinanteCatalogoRedis implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(AssinanteCatalogoRedis.class);

    private final StatefulRedisPubSubConnection<String, String> conexaoPubSub;
    private final SincronizadorCatalogo sincronizador;

    /**
     * Cria o assinante abrindo uma conexao Pub/Sub dedicada no Lettuce.
     *
     * @param redisConexao  gerenciador de conexoes Redis
     * @param sincronizador componente que processa eventos do catalogo recebidos
     */
    public AssinanteCatalogoRedis(RedisConexao redisConexao, SincronizadorCatalogo sincronizador) {
        this.conexaoPubSub = redisConexao.abrirConexaoPubSub();
        this.sincronizador = sincronizador;
    }

    /**
     * Registra o listener e inicia a inscricao no canal {@value CanaisRedis#CANAL_CATALOGO}.
     */
    public void iniciarInscricao() {
        conexaoPubSub.addListener(new RedisPubSubAdapter<>() {
            @Override
            public void message(String canal, String mensagem) {
                if (!CanaisRedis.CANAL_CATALOGO.equals(canal)) {
                    return;
                }
                try {
                    boolean aplicado = sincronizador.processarMensagemRecebida(mensagem);
                    LOGGER.info("Mensagem recebida em {} (aplicada={})", canal, aplicado);
                } catch (RuntimeException e) {
                    LOGGER.error("Erro ao processar mensagem no canal {}: {}", canal, e.getMessage());
                }
            }
        });
        conexaoPubSub.sync().subscribe(CanaisRedis.CANAL_CATALOGO);
        LOGGER.info("Inscrito no canal Redis {}", CanaisRedis.CANAL_CATALOGO);
    }

    /**
     * Encerra a conexao Pub/Sub com o Redis.
     */
    @Override
    public void close() {
        conexaoPubSub.close();
    }
}
