package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.redis.RedisConexao;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Assinante Redis Pub/Sub conectado ao canal {@value CanaisRedis#CANAL_ATIVOS}
 * que encaminha cada mensagem recebida ao {@link SincronizadorAtivo}.
 */
public class AssinanteAtivosRedis implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(AssinanteAtivosRedis.class);

    private final StatefulRedisPubSubConnection<String, String> conexaoPubSub;
    private final SincronizadorAtivo sincronizador;

    /**
     * Cria o assinante abrindo uma conexao Pub/Sub dedicada no Lettuce.
     *
     * @param redisConexao  gerenciador de conexoes Redis
     * @param sincronizador componente que processa eventos de ativos recebidos
     */
    public AssinanteAtivosRedis(RedisConexao redisConexao, SincronizadorAtivo sincronizador) {
        this.conexaoPubSub = redisConexao.abrirConexaoPubSub();
        this.sincronizador = sincronizador;
    }

    /**
     * Registra o listener e inicia a inscricao no canal {@value CanaisRedis#CANAL_ATIVOS}.
     */
    public void iniciarInscricao() {
        conexaoPubSub.addListener(new RedisPubSubAdapter<>() {
            @Override
            public void message(String canal, String mensagem) {
                if (!CanaisRedis.CANAL_ATIVOS.equals(canal)) {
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
        conexaoPubSub.sync().subscribe(CanaisRedis.CANAL_ATIVOS);
        LOGGER.info("Inscrito no canal Redis {}", CanaisRedis.CANAL_ATIVOS);
    }

    /**
     * Cancela a inscricao e encerra a conexao Pub/Sub.
     */
    @Override
    public void close() {
        conexaoPubSub.close();
    }
}
