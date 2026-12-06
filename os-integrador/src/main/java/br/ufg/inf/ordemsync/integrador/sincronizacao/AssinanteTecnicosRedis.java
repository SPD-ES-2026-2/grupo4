package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.redis.RedisConexao;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Assinante Redis Pub/Sub conectado ao canal {@value CanaisRedis#CANAL_TECNICOS}
 * que encaminha cada mensagem recebida ao {@link SincronizadorTecnico}.
 */
public class AssinanteTecnicosRedis implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(AssinanteTecnicosRedis.class);

    private final StatefulRedisPubSubConnection<String, String> conexaoPubSub;
    private final SincronizadorTecnico sincronizador;

    /**
     * Cria o assinante abrindo uma conexao Pub/Sub dedicada no Lettuce.
     *
     * @param redisConexao  gerenciador de conexoes Redis
     * @param sincronizador componente que processa eventos de tecnicos recebidos
     */
    public AssinanteTecnicosRedis(RedisConexao redisConexao, SincronizadorTecnico sincronizador) {
        this.conexaoPubSub = redisConexao.abrirConexaoPubSub();
        this.sincronizador = sincronizador;
    }

    /**
     * Registra o listener e inicia a inscricao no canal {@value CanaisRedis#CANAL_TECNICOS}.
     */
    public void iniciarInscricao() {
        conexaoPubSub.addListener(new RedisPubSubAdapter<>() {
            @Override
            public void message(String canal, String mensagem) {
                if (!CanaisRedis.CANAL_TECNICOS.equals(canal)) {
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
        conexaoPubSub.sync().subscribe(CanaisRedis.CANAL_TECNICOS);
        LOGGER.info("Inscrito no canal Redis {}", CanaisRedis.CANAL_TECNICOS);
    }

    /**
     * Cancela a inscricao e encerra a conexao Pub/Sub.
     */
    @Override
    public void close() {
        conexaoPubSub.close();
    }
}
