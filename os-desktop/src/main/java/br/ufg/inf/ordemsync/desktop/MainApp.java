package br.ufg.inf.ordemsync.desktop;

import br.ufg.inf.ordemsync.desktop.controller.PrincipalController;
import br.ufg.inf.ordemsync.desktop.servico.AtivoDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.CatalogoDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.ClienteDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.DashboardDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.ExportadorOSService;
import br.ufg.inf.ordemsync.desktop.servico.OrdemServicoDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.TecnicoDesktopService;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.CatalogoItemRepositorio;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.ItemOrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.LaudoTecnicoRepositorio;
import br.ufg.inf.ordemsync.orm.OrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.TecnicoRepositorio;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;
import java.util.Objects;

/**
 * Classe principal da aplicacao desktop OrdemSync em JavaFX 21.
 * Inicializa o banco SQLite local em modo offline-first e carrega a interface MVC principal.
 */
public class MainApp extends Application {

    private static final String CAMINHO_BANCO_PADRAO = "dados/ordemsync.db";
    private Database database;

    /**
     * Construtor padrao utilizado pelo runtime JavaFX.
     */
    public MainApp() {
    }

    /**
     * Inicia a janela principal da aplicacao desktop.
     *
     * @param palcoPrincipal janela principal fornecida pelo runtime JavaFX
     * @throws Exception caso ocorra erro ao carregar o FXML ou inicializar o banco local
     */
    @Override
    public void start(Stage palcoPrincipal) throws Exception {
        String caminhoBanco = System.getProperty("ordemsync.db.path", CAMINHO_BANCO_PADRAO);
        this.database = Database.abrirArquivo(caminhoBanco);

        ClienteRepositorio clienteRepositorio = new ClienteRepositorio(database.getConnectionSource());
        AtivoRepositorio ativoRepositorio = new AtivoRepositorio(database.getConnectionSource());
        TecnicoRepositorio tecnicoRepositorio = new TecnicoRepositorio(database.getConnectionSource());
        OrdemServicoRepositorio ordemRepositorio = new OrdemServicoRepositorio(database.getConnectionSource());
        LaudoTecnicoRepositorio laudoRepositorio = new LaudoTecnicoRepositorio(database.getConnectionSource());
        CatalogoItemRepositorio catalogoRepositorio = new CatalogoItemRepositorio(database.getConnectionSource());
        ItemOrdemServicoRepositorio itemRepositorio = new ItemOrdemServicoRepositorio(
                database.getConnectionSource(), ordemRepositorio);
        OutboxRepositorio outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());

        ClienteDesktopService clienteService = new ClienteDesktopService(clienteRepositorio, outboxRepositorio);
        AtivoDesktopService ativoService = new AtivoDesktopService(
                ativoRepositorio, clienteRepositorio, outboxRepositorio);
        TecnicoDesktopService tecnicoService = new TecnicoDesktopService(tecnicoRepositorio, outboxRepositorio);
        CatalogoDesktopService catalogoService = new CatalogoDesktopService(
                database, catalogoRepositorio, outboxRepositorio);
        OrdemServicoDesktopService ordemServicoService = new OrdemServicoDesktopService(
                database, ordemRepositorio, laudoRepositorio,
                clienteRepositorio, ativoRepositorio, tecnicoRepositorio,
                catalogoRepositorio, itemRepositorio, outboxRepositorio);
        ExportadorOSService exportadorService = new ExportadorOSService(
                ordemRepositorio, laudoRepositorio, itemRepositorio);
        String urlApi = System.getProperty("ordemsync.api.url", "http://localhost:8080");
        DashboardDesktopService dashboardService = new DashboardDesktopService(
                ordemRepositorio, outboxRepositorio, urlApi);

        URL fxmlUrl = Objects.requireNonNull(
                getClass().getResource("/br/ufg/inf/ordemsync/desktop/principal.fxml"),
                "Arquivo principal.fxml nao encontrado");
        FXMLLoader carregador = new FXMLLoader(fxmlUrl);
        Parent raiz = carregador.load();

        PrincipalController controlador = carregador.getController();
        controlador.configurarServicos(
                clienteService, ativoService, tecnicoService,
                ordemServicoService, catalogoService, exportadorService, dashboardService);

        Scene cena = new Scene(raiz, 1180, 740);
        URL cssUrl = Objects.requireNonNull(
                getClass().getResource("/br/ufg/inf/ordemsync/desktop/estilo.css"),
                "Arquivo estilo.css nao encontrado");
        cena.getStylesheets().add(cssUrl.toExternalForm());

        palcoPrincipal.setTitle("OrdemSync Desktop — Gestao de Ordens de Servico");
        palcoPrincipal.setMinWidth(960);
        palcoPrincipal.setMinHeight(620);
        palcoPrincipal.setScene(cena);
        palcoPrincipal.show();
    }

    /**
     * Libera a conexao com o banco SQLite ao encerrar o aplicativo.
     */
    @Override
    public void stop() {
        if (database != null) {
            database.close();
        }
    }

    /**
     * Ponto de entrada da aplicacao JavaFX.
     *
     * @param args argumentos de linha de comando
     */
    public static void main(String[] args) {
        launch(args);
    }
}
