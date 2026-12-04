package br.ufg.inf.ordemsync.desktop.controller;

import br.ufg.inf.ordemsync.desktop.servico.AtivoDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.CatalogoDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.ClienteDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.DashboardDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.ExportadorOSService;
import br.ufg.inf.ordemsync.desktop.servico.OrdemServicoDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.TecnicoDesktopService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Objects;

/**
 * Controlador da casca principal do aplicativo desktop, responsavel pelo menu lateral
 * e pela alternancia de telas na area de conteudo.
 */
public class PrincipalController {

    @FXML
    private StackPane areaConteudo;

    @FXML
    private Label rotuloOutbox;

    @FXML
    private Button btnDashboard;

    @FXML
    private Button btnClientes;

    @FXML
    private Button btnAtivos;

    @FXML
    private Button btnOrdens;

    @FXML
    private Button btnCatalogo;

    @FXML
    private Button btnTecnicos;

    @FXML
    private Button btnSincronizacao;

    private ClienteDesktopService clienteService;
    private AtivoDesktopService ativoService;
    private TecnicoDesktopService tecnicoService;
    private OrdemServicoDesktopService ordemServicoService;
    private CatalogoDesktopService catalogoService;
    private ExportadorOSService exportadorService;
    private DashboardDesktopService dashboardService;
    private DashboardController dashboardControllerAtivo;

    /**
     * Construtor padrao instanciado pelo {@code FXMLLoader}.
     */
    public PrincipalController() {
    }

    /**
     * Injeta os servicos de dominio e abre a tela principal de ordens de servico.
     *
     * @param clienteService      servico de manutencao de clientes
     * @param ativoService        servico de manutencao de ativos
     * @param tecnicoService      servico de manutencao de tecnicos
     * @param ordemServicoService servico de manutencao de ordens de servico e laudos 1:1
     */
    public void configurarServicos(
            ClienteDesktopService clienteService,
            AtivoDesktopService ativoService,
            TecnicoDesktopService tecnicoService,
            OrdemServicoDesktopService ordemServicoService) {
        configurarServicos(
                clienteService, ativoService, tecnicoService, ordemServicoService, null, new ExportadorOSService());
    }

    /**
     * Injeta todos os servicos de dominio, incluindo catalogo de pecas/servicos e exportador JSON/XML.
     *
     * @param clienteService      servico de manutencao de clientes
     * @param ativoService        servico de manutencao de ativos
     * @param tecnicoService      servico de manutencao de tecnicos
     * @param ordemServicoService servico de manutencao de ordens de servico, itens N:M e laudos 1:1
     * @param catalogoService     servico de manutencao do catalogo de pecas e servicos
     * @param exportadorService   servico de exportacao de OS em JSON e XML
     */
    public void configurarServicos(
            ClienteDesktopService clienteService,
            AtivoDesktopService ativoService,
            TecnicoDesktopService tecnicoService,
            OrdemServicoDesktopService ordemServicoService,
            CatalogoDesktopService catalogoService,
            ExportadorOSService exportadorService) {
        configurarServicos(
                clienteService, ativoService, tecnicoService,
                ordemServicoService, catalogoService, exportadorService, null);
    }

    /**
     * Injeta todos os servicos de dominio e o servico do dashboard inicial, abrindo o Dashboard
     * operacional como tela de entrada quando disponivel.
     *
     * @param clienteService      servico de manutencao de clientes
     * @param ativoService        servico de manutencao de ativos
     * @param tecnicoService      servico de manutencao de tecnicos
     * @param ordemServicoService servico de manutencao de ordens de servico, itens N:M e laudos 1:1
     * @param catalogoService     servico de manutencao do catalogo de pecas e servicos
     * @param exportadorService   servico de exportacao de OS em JSON e XML
     * @param dashboardService    servico de indicadores e conectividade do dashboard inicial
     */
    public void configurarServicos(
            ClienteDesktopService clienteService,
            AtivoDesktopService ativoService,
            TecnicoDesktopService tecnicoService,
            OrdemServicoDesktopService ordemServicoService,
            CatalogoDesktopService catalogoService,
            ExportadorOSService exportadorService,
            DashboardDesktopService dashboardService) {
        this.clienteService = clienteService;
        this.ativoService = ativoService;
        this.tecnicoService = tecnicoService;
        this.ordemServicoService = ordemServicoService;
        this.catalogoService = catalogoService;
        this.exportadorService = exportadorService != null ? exportadorService : new ExportadorOSService();
        this.dashboardService = dashboardService;
        atualizarContadorOutbox();
        if (dashboardService != null) {
            abrirDashboard();
        } else if (ordemServicoService != null) {
            abrirOrdens();
        } else {
            abrirClientes();
        }
    }

    /**
     * Carrega o Dashboard operacional inicial com cards de status, ordens urgentes,
     * decisoes vindas do portal web e indicador Online/Offline.
     */
    @FXML
    public void abrirDashboard() {
        encerrarDashboardAtivo();
        marcarBotaoAtivo(btnDashboard);
        if (dashboardService == null) {
            exibirPainelInformativo("Dashboard indisponivel", "Servico de indicadores nao inicializado.");
            return;
        }
        try {
            URL url = Objects.requireNonNull(
                    getClass().getResource("/br/ufg/inf/ordemsync/desktop/dashboard.fxml"),
                    "Arquivo dashboard.fxml nao encontrado");
            FXMLLoader carregador = new FXMLLoader(url);
            Node tela = carregador.load();

            DashboardController controlador = carregador.getController();
            controlador.configurar(dashboardService, this::atualizarContadorOutbox);
            this.dashboardControllerAtivo = controlador;
            areaConteudo.getChildren().setAll(tela);
        } catch (IOException e) {
            exibirPainelInformativo("Erro ao carregar tela", "Nao foi possivel abrir o dashboard inicial.");
        }
    }

    /**
     * Carrega a tela de cadastro e listagem de clientes na area central.
     */
    @FXML
    public void abrirClientes() {
        marcarBotaoAtivo(btnClientes);
        try {
            URL url = Objects.requireNonNull(
                    getClass().getResource("/br/ufg/inf/ordemsync/desktop/clientes.fxml"),
                    "Arquivo clientes.fxml nao encontrado");
            FXMLLoader carregador = new FXMLLoader(url);
            Node tela = carregador.load();

            ClienteController controlador = carregador.getController();
            controlador.configurar(clienteService, this::atualizarContadorOutbox);
            areaConteudo.getChildren().setAll(tela);
        } catch (IOException e) {
            exibirPainelInformativo("Erro ao carregar tela", "Nao foi possivel abrir o modulo de clientes.");
        }
    }

    /**
     * Carrega a tela de cadastro e listagem de ativos vinculados a clientes.
     */
    @FXML
    public void abrirAtivos() {
        marcarBotaoAtivo(btnAtivos);
        try {
            URL url = Objects.requireNonNull(
                    getClass().getResource("/br/ufg/inf/ordemsync/desktop/ativos.fxml"),
                    "Arquivo ativos.fxml nao encontrado");
            FXMLLoader carregador = new FXMLLoader(url);
            Node tela = carregador.load();

            AtivoController controlador = carregador.getController();
            controlador.configurar(ativoService, this::atualizarContadorOutbox);
            areaConteudo.getChildren().setAll(tela);
        } catch (IOException e) {
            exibirPainelInformativo("Erro ao carregar tela", "Nao foi possivel abrir o modulo de ativos.");
        }
    }

    /**
     * Carrega a tela principal de gestao de ordens de servico e laudos tecnicos 1:1.
     */
    @FXML
    public void abrirOrdens() {
        marcarBotaoAtivo(btnOrdens);
        try {
            URL url = Objects.requireNonNull(
                    getClass().getResource("/br/ufg/inf/ordemsync/desktop/ordens_servico.fxml"),
                    "Arquivo ordens_servico.fxml nao encontrado");
            FXMLLoader carregador = new FXMLLoader(url);
            Node tela = carregador.load();

            OrdemServicoController controlador = carregador.getController();
            controlador.configurar(ordemServicoService, exportadorService, this::atualizarContadorOutbox);
            areaConteudo.getChildren().setAll(tela);
        } catch (IOException e) {
            exibirPainelInformativo("Erro ao carregar tela", "Nao foi possivel abrir o modulo de ordens de servico.");
        }
    }

    /**
     * Carrega a tela de cadastro e manutencao do catalogo de pecas e servicos.
     */
    @FXML
    public void abrirCatalogo() {
        marcarBotaoAtivo(btnCatalogo);
        try {
            URL url = Objects.requireNonNull(
                    getClass().getResource("/br/ufg/inf/ordemsync/desktop/catalogo.fxml"),
                    "Arquivo catalogo.fxml nao encontrado");
            FXMLLoader carregador = new FXMLLoader(url);
            Node tela = carregador.load();

            CatalogoController controlador = carregador.getController();
            controlador.configurar(catalogoService, this::atualizarContadorOutbox);
            areaConteudo.getChildren().setAll(tela);
        } catch (IOException e) {
            exibirPainelInformativo("Erro ao carregar tela", "Nao foi possivel abrir o modulo de catalogo.");
        }
    }

    /**
     * Carrega a tela de cadastro e gestao de tecnicos na area central.
     */
    @FXML
    public void abrirTecnicos() {
        marcarBotaoAtivo(btnTecnicos);
        try {
            URL url = Objects.requireNonNull(
                    getClass().getResource("/br/ufg/inf/ordemsync/desktop/tecnicos.fxml"),
                    "Arquivo tecnicos.fxml nao encontrado");
            FXMLLoader carregador = new FXMLLoader(url);
            Node tela = carregador.load();

            TecnicoController controlador = carregador.getController();
            controlador.configurar(tecnicoService, this::atualizarContadorOutbox);
            areaConteudo.getChildren().setAll(tela);
        } catch (IOException e) {
            exibirPainelInformativo("Erro ao carregar tela", "Nao foi possivel abrir o modulo de tecnicos.");
        }
    }

    /**
     * Exibe tela reservada para monitoramento da fila de sincronizacao.
     */
    @FXML
    public void abrirSincronizacao() {
        marcarBotaoAtivo(btnSincronizacao);
        int pendentes = clienteService != null ? clienteService.contarEventosPendentes() : 0;
        exibirPainelInformativo(
                "Monitor de Sincronizacao (Outbox)",
                "Eventos locais aguardando envio pelo integrador Redis: " + pendentes + ".");
    }

    /**
     * Atualiza o indicador de eventos pendentes no rodape da barra lateral.
     */
    public void atualizarContadorOutbox() {
        if (clienteService == null || rotuloOutbox == null) {
            return;
        }
        int pendentes = clienteService.contarEventosPendentes();
        rotuloOutbox.setText("Outbox pendente: " + pendentes);
    }

    private void marcarBotaoAtivo(Button ativo) {
        if (ativo != btnDashboard) {
            encerrarDashboardAtivo();
        }
        List<Button> botoes = List.of(
                btnDashboard, btnClientes, btnAtivos, btnOrdens, btnCatalogo, btnTecnicos, btnSincronizacao);
        for (Button botao : botoes) {
            if (botao != null) {
                botao.getStyleClass().remove("nav-button-ativo");
            }
        }
        if (ativo != null && !ativo.getStyleClass().contains("nav-button-ativo")) {
            ativo.getStyleClass().add("nav-button-ativo");
        }
    }

    private void encerrarDashboardAtivo() {
        if (dashboardControllerAtivo != null) {
            dashboardControllerAtivo.pararAtualizacaoAutomatica();
            dashboardControllerAtivo = null;
        }
    }

    private void exibirPainelInformativo(String titulo, String descricao) {
        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("titulo-pagina");

        Label lblDescricao = new Label(descricao);
        lblDescricao.getStyleClass().add("subtitulo-pagina");
        lblDescricao.setWrapText(true);

        VBox cartao = new VBox(10, lblTitulo, lblDescricao);
        cartao.getStyleClass().add("cartao");
        cartao.setMaxWidth(560);
        cartao.setAlignment(Pos.CENTER_LEFT);

        VBox container = new VBox(cartao);
        container.setAlignment(Pos.CENTER);
        container.getStyleClass().add("painel-central");
        areaConteudo.getChildren().setAll(container);
    }
}
