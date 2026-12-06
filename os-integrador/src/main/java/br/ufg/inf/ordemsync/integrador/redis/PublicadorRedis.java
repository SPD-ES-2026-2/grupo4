package br.ufg.inf.ordemsync.integrador.redis;

import io.lettuce.core.api.StatefulRedisConnection;

/**
 * Implementacao de {@link PublicadorEventos} que envia mensagens ao Redis via comando {@code PUBLISH}.
 */
public class PublicadorRedis implements PublicadorEventos, AutoCloseable {

    private final StatefulRedisConnection<String, String> conexao;

    /**
     * Cria um publicador abrindo uma conexao de comandos a partir de {@link RedisConexao}.
     *
     * @param redisConexao gerenciador de conexoes Redis
     */
    public PublicadorRedis(RedisConexao redisConexao) {
        this.conexao = redisConexao.abrirConexaoComandos();
    }

    /**
     * Publica a mensagem JSON no canal Redis informado.
     *
     * @param canal        nome do canal Redis
     * @param mensagemJson carga util serializada
     */
    @Override
    public void publicar(String canal, String mensagemJson) {
        conexao.sync().publish(canal, mensagemJson);
    }

    /**
     * Fecha a conexao de publicacao com o Redis.
     */
    @Override
    public void close() {
        conexao.close();
    }
}
