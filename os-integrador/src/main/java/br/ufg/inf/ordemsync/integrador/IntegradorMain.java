package br.ufg.inf.ordemsync.integrador;

import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.PublicadorRedis;
import br.ufg.inf.ordemsync.integrador.redis.RedisConexao;
import br.ufg.inf.ordemsync.integrador.sincronizacao.AntiLoopHashService;
import br.ufg.inf.ordemsync.integrador.sincronizacao.AssinanteAtivosRedis;
import br.ufg.inf.ordemsync.integrador.sincronizacao.AssinanteCatalogoRedis;
import br.ufg.inf.ordemsync.integrador.sincronizacao.AssinanteClientesRedis;
import br.ufg.inf.ordemsync.integrador.sincronizacao.AssinanteOsOdmParaOrmRedis;
import br.ufg.inf.ordemsync.integrador.sincronizacao.AssinanteOsOrmParaOdmRedis;
import br.ufg.inf.ordemsync.integrador.sincronizacao.AssinanteTecnicosRedis;
import br.ufg.inf.ordemsync.integrador.sincronizacao.AtivoApiClient;
import br.ufg.inf.ordemsync.integrador.sincronizacao.CatalogoApiClient;
import br.ufg.inf.ordemsync.integrador.sincronizacao.ClienteApiClient;
import br.ufg.inf.ordemsync.integrador.sincronizacao.MonitorOutboxService;
import br.ufg.inf.ordemsync.integrador.sincronizacao.OrdemServicoApiClient;
import br.ufg.inf.ordemsync.integrador.sincronizacao.SincronizadorAtivo;
import br.ufg.inf.ordemsync.integrador.sincronizacao.SincronizadorCatalogo;
import br.ufg.inf.ordemsync.integrador.sincronizacao.SincronizadorCliente;
import br.ufg.inf.ordemsync.integrador.sincronizacao.SincronizadorOsOdmParaOrm;
import br.ufg.inf.ordemsync.integrador.sincronizacao.SincronizadorOsOrmParaOdm;
import br.ufg.inf.ordemsync.integrador.sincronizacao.SincronizadorTecnico;
import br.ufg.inf.ordemsync.integrador.sincronizacao.TecnicoApiClient;
import br.ufg.inf.ordemsync.integrador.sincronizacao.TelemetriaSincronizacaoApiClient;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.CatalogoItemRepositorio;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.OrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.TecnicoRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ponto de entrada do daemon {@code os-integrador}, responsavel por executar o
 * {@link MonitorOutboxService} sobre a fila local {@code EventoOutbox} e manter assinaturas
 * ativas no barramento Redis Pub/Sub para clientes, ativos, tecnicos e ordens de servico.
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
        AtivoRepositorio ativoRepositorio = new AtivoRepositorio(database.getConnectionSource());
        TecnicoRepositorio tecnicoRepositorio = new TecnicoRepositorio(database.getConnectionSource());
        CatalogoItemRepositorio catalogoRepositorio = new CatalogoItemRepositorio(database.getConnectionSource());
        OrdemServicoRepositorio ordemRepositorio = new OrdemServicoRepositorio(database.getConnectionSource());
        OutboxRepositorio outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        MapeamentoIdRepositorio mapeamentoRepositorio = new MapeamentoIdRepositorio(database.getConnectionSource());

        RedisConexao redisConexao = new RedisConexao(uriRedis);
        PublicadorRedis publicador = new PublicadorRedis(redisConexao);
        AntiLoopHashService antiLoopService = new AntiLoopHashService();

        ClienteApiClient clienteApiClient = new ClienteApiClient(urlApi);
        AtivoApiClient ativoApiClient = new AtivoApiClient(urlApi);
        TecnicoApiClient tecnicoApiClient = new TecnicoApiClient(urlApi);
        CatalogoApiClient catalogoApiClient = new CatalogoApiClient(urlApi);
        OrdemServicoApiClient ordemApiClient = new OrdemServicoApiClient(urlApi);
        TelemetriaSincronizacaoApiClient telemetriaApiClient = new TelemetriaSincronizacaoApiClient(urlApi);

        SincronizadorCliente sincronizadorCliente = new SincronizadorCliente(
                clienteRepositorio, outboxRepositorio, mapeamentoRepositorio, publicador,
                clienteApiClient, antiLoopService);
        SincronizadorAtivo sincronizadorAtivo = new SincronizadorAtivo(
                ativoRepositorio, clienteRepositorio, outboxRepositorio, mapeamentoRepositorio,
                publicador, ativoApiClient, antiLoopService);
        SincronizadorTecnico sincronizadorTecnico = new SincronizadorTecnico(
                tecnicoRepositorio, outboxRepositorio, mapeamentoRepositorio, publicador,
                tecnicoApiClient, antiLoopService);
        SincronizadorCatalogo sincronizadorCatalogo = new SincronizadorCatalogo(
                catalogoRepositorio, outboxRepositorio, mapeamentoRepositorio, publicador,
                catalogoApiClient, antiLoopService);
        SincronizadorOsOrmParaOdm sincronizadorOs = new SincronizadorOsOrmParaOdm(
                mapeamentoRepositorio, ordemApiClient, antiLoopService, telemetriaApiClient);
        SincronizadorOsOdmParaOrm sincronizadorOsReverso = new SincronizadorOsOdmParaOrm(
                ordemRepositorio, mapeamentoRepositorio, antiLoopService, telemetriaApiClient);

        AssinanteClientesRedis assinanteClientes = new AssinanteClientesRedis(redisConexao, sincronizadorCliente);
        AssinanteAtivosRedis assinanteAtivos = new AssinanteAtivosRedis(redisConexao, sincronizadorAtivo);
        AssinanteTecnicosRedis assinanteTecnicos = new AssinanteTecnicosRedis(redisConexao, sincronizadorTecnico);
        AssinanteCatalogoRedis assinanteCatalogo = new AssinanteCatalogoRedis(redisConexao, sincronizadorCatalogo);
        AssinanteOsOrmParaOdmRedis assinanteOs = new AssinanteOsOrmParaOdmRedis(redisConexao, sincronizadorOs);
        AssinanteOsOdmParaOrmRedis assinanteOsReverso = new AssinanteOsOdmParaOrmRedis(
                redisConexao, sincronizadorOsReverso);

        assinanteClientes.iniciarInscricao();
        assinanteAtivos.iniciarInscricao();
        assinanteTecnicos.iniciarInscricao();
        assinanteCatalogo.iniciarInscricao();
        assinanteOs.iniciarInscricao();
        assinanteOsReverso.iniciarInscricao();

        MonitorOutboxService monitorOutbox = new MonitorOutboxService(
                outboxRepositorio,
                mapeamentoRepositorio,
                publicador,
                sincronizadorCliente,
                sincronizadorAtivo,
                sincronizadorTecnico,
                sincronizadorCatalogo,
                MonitorOutboxService.LIMITE_PADRAO_TENTATIVAS);
        monitorOutbox.iniciarMonitoramento(5);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            monitorOutbox.close();
            assinanteClientes.close();
            assinanteAtivos.close();
            assinanteTecnicos.close();
            assinanteCatalogo.close();
            assinanteOs.close();
            assinanteOsReverso.close();
            publicador.close();
            redisConexao.close();
            database.close();
            LOGGER.info("Integrador OrdemSync encerrado.");
        }));
    }
}
