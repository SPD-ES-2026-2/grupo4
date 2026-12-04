package br.ufg.inf.ordemsync.desktop.controller;

import br.ufg.inf.ordemsync.desktop.servico.ClienteDesktopService;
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
    private Button btnClientes;

    @FXML
    private Button btnEquipamentos;

    @FXML
    private Button btnOrdens;

    @FXML
    private Button btnTecnicos;

    @FXML
    private Button btnSincronizacao;

    private ClienteDesktopService clienteService;

    /**
     * Construtor padrao instanciado pelo {@code FXMLLoader}.
     */
    public PrincipalController() {
    }

    /**
     * Injeta os servicos de dominio e abre a tela inicial de clientes.
     *
     * @param clienteService servico de manutencao de clientes
     */
    public void configurarServicos(ClienteDesktopService clienteService) {
        this.clienteService = clienteService;
        atualizarContadorOutbox();
        abrirClientes();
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
     * Exibe tela reservada para o modulo de equipamentos (proxima fatia).
     */
    @FXML
    public void abrirEquipamentos() {
        marcarBotaoAtivo(btnEquipamentos);
        exibirPainelInformativo(
                "Modulo de Equipamentos",
                "O cadastro de equipamentos vinculados a clientes sera habilitado na proxima etapa do cronograma.");
    }

    /**
     * Exibe tela reservada para o modulo de ordens de servico (proxima fatia).
     */
    @FXML
    public void abrirOrdens() {
        marcarBotaoAtivo(btnOrdens);
        exibirPainelInformativo(
                "Modulo de Ordens de Servico",
                "A abertura de OS, diagnostico, orcamento e historico de status sera integrada nas proximas entregas.");
    }

    /**
     * Exibe tela reservada para o modulo de tecnicos (proxima fatia).
     */
    @FXML
    public void abrirTecnicos() {
        marcarBotaoAtivo(btnTecnicos);
        exibirPainelInformativo(
                "Modulo de Tecnicos",
                "O gerenciamento de tecnicos e especialidades sera disponibilizado nas proximas entregas.");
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
        List<Button> botoes = List.of(btnClientes, btnEquipamentos, btnOrdens, btnTecnicos, btnSincronizacao);
        for (Button botao : botoes) {
            botao.getStyleClass().remove("nav-button-ativo");
        }
        if (ativo != null && !ativo.getStyleClass().contains("nav-button-ativo")) {
            ativo.getStyleClass().add("nav-button-ativo");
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
