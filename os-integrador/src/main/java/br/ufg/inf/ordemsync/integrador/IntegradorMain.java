package br.ufg.inf.ordemsync.integrador;

import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.PublicadorRedis;
import br.ufg.inf.ordemsync.integrador.redis.RedisConexao;
import br.ufg.inf.ordemsync.integrador.sincronizacao.AssinanteClientesRedis;
import br.ufg.inf.ordemsync.integrador.sincronizacao.ClienteApiClient;
import br.ufg.inf.ordemsync.integrador.sincronizacao.SincronizadorCliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Ponto de entrada do daemon {@code os-integrador}, responsavel por drenar a fila local
 * {@code EventoOutbox} e manter a assinatura ativa no barramento Redis Pub/Sub.
 */
public final class IntegradorMain {

    private static final Logger LOGGER = LoggerFactory.getLogger(IntegradorMain.class);

    private IntegradorMain() {
    }

    /**
     * Inicia o integrador conectando ao SQLite local, ao Redis e a API REST {@code os-api}.
     *
     * @param args argumentos de linha de comando
     */
    public static void main(String[] args) {
        String caminhoBanco = System.getProperty("ordemsync.db.path", "dados/ordemsync.db");
        String uriRedis = System.getProperty("ordemsync.redis.uri", RedisConexao.URI_PADRAO);
        String urlApi = System.getProperty("ordemsync.api.url", "http://localhost:8080");

        Database database = Database.abrirArquivo(caminhoBanco);
        database.criarTabelas(MapeamentoId.class);

        ClienteRepositorio clienteRepositorio = new ClienteRepositorio(database.getConnectionSource());
        OutboxRepositorio outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        MapeamentoIdRepositorio mapeamentoRepositorio = new MapeamentoIdRepositorio(database.getConnectionSource());

        RedisConexao redisConexao = new RedisConexao(uriRedis);
        PublicadorRedis publicador = new PublicadorRedis(redisConexao);
        ClienteApiClient apiClient = new ClienteApiClient(urlApi);

        SincronizadorCliente sincronizador = new SincronizadorCliente(
                clienteRepositorio, outboxRepositorio, mapeamentoRepositorio, publicador, apiClient);

        AssinanteClientesRedis assinante = new AssinanteClientesRedis(redisConexao, sincronizador);
        assinante.iniciarInscricao();

        ScheduledExecutorService agendador = Executors.newSingleThreadScheduledExecutor();
        agendador.scheduleAtFixedRate(() -> {
            try {
                int enviados = sincronizador.processarOutboxPendentes();
                if (enviados > 0) {
                    LOGGER.info("Publicados {} eventos pendentes de clientes no Redis.", enviados);
                }
            } catch (RuntimeException e) {
                LOGGER.warn("Falha no ciclo de leitura do outbox: {}", e.getMessage());
            }
        }, 0, 5, TimeUnit.SECONDS);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            agendador.shutdownNow();
            assinante.close();
            publicador.close();
            redisConexao.close();
            database.close();
            LOGGER.info("Integrador OrdemSync encerrado.");
        }));
    }
}
