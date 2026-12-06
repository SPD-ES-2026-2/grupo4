package br.ufg.inf.ordemsync.integrador.redis;

import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;

/**
 * Gerencia a fabrica de conexoes Redis utilizando o cliente reativo/assincrono Lettuce.
 */
public class RedisConexao implements AutoCloseable {

    /** URI padrao para o servidor Redis local configurado no Docker Compose. */
    public static final String URI_PADRAO = "redis://localhost:6379";

    private final String uri;
    private final RedisClient redisClient;

    /**
     * Inicializa o cliente Lettuce apontando para o servidor Redis padrao ({@value #URI_PADRAO}).
     */
    public RedisConexao() {
        this(URI_PADRAO);
    }

    /**
     * Inicializa o cliente Lettuce para a URI Redis informada.
     *
     * @param uri endereco de conexao no formato {@code redis://host:porta}
     */
    public RedisConexao(String uri) {
        this.uri = uri;
        this.redisClient = RedisClient.create(uri);
    }

    /**
     * Abre uma conexao de comandos regulares (ex.: {@code PUBLISH}, {@code PING}).
     *
     * @return conexao Lettuce ativa para comandos sincronos e assincronos
     */
    public StatefulRedisConnection<String, String> abrirConexaoComandos() {
        return redisClient.connect();
    }

    /**
     * Abre uma conexao dedicada ao protocolo Publish/Subscribe do Redis.
     *
     * @return conexao Pub/Sub Lettuce ativa
     */
    public StatefulRedisPubSubConnection<String, String> abrirConexaoPubSub() {
        return redisClient.connectPubSub();
    }

    /**
     * Verifica se o servidor Redis esta acessivel respondendo ao comando {@code PING}.
     *
     * @return {@code true} quando o servidor responder {@code PONG}, {@code false} em caso de falha
     */
    public boolean testarConexao() {
        try (StatefulRedisConnection<String, String> conexao = abrirConexaoComandos()) {
            return "PONG".equalsIgnoreCase(conexao.sync().ping());
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Retorna a URI Redis configurada nesta instancia.
     *
     * @return URI de conexao
     */
    public String getUri() {
        return uri;
    }

    /**
     * Encerra o cliente Lettuce e libera threads do pool Netty.
     */
    @Override
    public void close() {
        redisClient.shutdown();
    }
}
