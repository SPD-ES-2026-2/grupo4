package br.ufg.inf.ordemsync.desktop.controller;

import br.ufg.inf.ordemsync.desktop.servico.DashboardDesktopService;
import br.ufg.inf.ordemsync.desktop.servico.DashboardDesktopService.ResumoDashboard;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.StatusOrdemServico;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.util.Duration;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Controlador JavaFX do Dashboard inicial do {@code os-desktop}.
 * Exibe contadores de ordens por status, tabela de ordens urgentes, decisoes recentes
 * vindas do portal web via sincronizacao reversa ODM para ORM e indicador Online/Offline.
 */
public class DashboardController {

    private static final DateTimeFormatter FORMATADOR_HORA = DateTimeFormatter.ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    @FXML
    private Label lblIndicadorConexao;

    @FXML
    private Label lblResumoTopo;

    @FXML
    private Label lblContadorAberta;

    @FXML
    private Label lblContadorDiagnostico;

    @FXML
    private Label lblContadorAguardando;

    @FXML
    private Label lblContadorExecucao;

    @FXML
    private Label lblContadorConcluida;

    @FXML
    private Label lblContadorCancelada;

    @FXML
    private TableView<OrdemServico> tabelaUrgentes;

    @FXML
    private TableColumn<OrdemServico, String> colUrgProtocolo;

    @FXML
    private TableColumn<OrdemServico, String> colUrgTitulo;

    @FXML
    private TableColumn<OrdemServico, String> colUrgCliente;

    @FXML
    private TableColumn<OrdemServico, String> colUrgPrioridade;

    @FXML
    private TableColumn<OrdemServico, String> colUrgStatus;

    @FXML
    private TableView<OrdemServico> tabelaDecisoes;

    @FXML
    private TableColumn<OrdemServico, String> colDecProtocolo;

    @FXML
    private TableColumn<OrdemServico, String> colDecTitulo;

    @FXML
    private TableColumn<OrdemServico, String> colDecDecisao;

    @FXML
    private TableColumn<OrdemServico, String> colDecStatus;

    @FXML
    private TableColumn<OrdemServico, String> colDecComentario;

    private DashboardDesktopService dashboardService;
    private Runnable onAtualizarOutbox;
    private Timeline atualizadorPeriodico;

    /**
     * Construtor padrao instanciado pelo {@code FXMLLoader}.
     */
    public DashboardController() {
    }

    /**
     * Configura as colunas das tabelas do dashboard na inicializacao do FXML.
     */
    @FXML
    public void initialize() {
        colUrgProtocolo.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getProtocolo() != null ? cell.getValue().getProtocolo() : "-"));
        colUrgTitulo.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getTitulo() != null ? cell.getValue().getTitulo() : "-"));
        colUrgCliente.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getCliente() != null && cell.getValue().getCliente().getNome() != null
                        ? cell.getValue().getCliente().getNome()
                        : "-"));
        colUrgPrioridade.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getPrioridade() != null ? cell.getValue().getPrioridade().name() : "-"));
        colUrgStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getStatus() != null ? cell.getValue().getStatus().getDescricao() : "-"));

        colDecProtocolo.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getProtocolo() != null ? cell.getValue().getProtocolo() : "-"));
        colDecTitulo.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getTitulo() != null ? cell.getValue().getTitulo() : "-"));
        colDecDecisao.setCellValueFactory(cell -> {
            Boolean aprovada = cell.getValue().getAprovadaPeloCliente();
            String rotulo = Boolean.TRUE.equals(aprovada)
                    ? "Orcamento Aprovado"
                    : (Boolean.FALSE.equals(aprovada) ? "Revisao Solicitada" : "Pendente");
            return new SimpleStringProperty(rotulo);
        });
        colDecStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getStatus() != null ? cell.getValue().getStatus().getDescricao() : "-"));
        colDecComentario.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getComentarioCliente() != null && !cell.getValue().getComentarioCliente().isBlank()
                        ? cell.getValue().getComentarioCliente()
                        : "Sem comentario"));
    }

    /**
     * Injeta o servico do dashboard, carrega os dados imediatamente e inicia a atualizacao
     * periodica automatica a cada 5 segundos para refletir decisoes vindas da Web no SQLite.
     *
     * @param dashboardService  servico de coleta de indicadores locais
     * @param onAtualizarOutbox callback para sincronizar o contador de outbox na barra lateral
     */
    public void configurar(DashboardDesktopService dashboardService, Runnable onAtualizarOutbox) {
        this.dashboardService = dashboardService;
        this.onAtualizarOutbox = onAtualizarOutbox;
        atualizarDashboard();
        iniciarAtualizacaoAutomatica();
    }

    /**
     * Recarrega todos os cards, tabelas e indicador Online/Offline a partir do SQLite local.
     */
    @FXML
    public void atualizarDashboard() {
        if (dashboardService == null) {
            return;
        }
        ResumoDashboard resumo = dashboardService.carregarResumo();
        Map<StatusOrdemServico, Long> contadores = resumo.contadoresPorStatus();

        lblContadorAberta.setText(String.valueOf(contadores.getOrDefault(StatusOrdemServico.ABERTA, 0L)));
        lblContadorDiagnostico.setText(String.valueOf(contadores.getOrDefault(StatusOrdemServico.EM_DIAGNOSTICO, 0L)));
        lblContadorAguardando.setText(
                String.valueOf(contadores.getOrDefault(StatusOrdemServico.AGUARDANDO_APROVACAO, 0L)));
        lblContadorExecucao.setText(String.valueOf(contadores.getOrDefault(StatusOrdemServico.EM_EXECUCAO, 0L)));
        lblContadorConcluida.setText(String.valueOf(contadores.getOrDefault(StatusOrdemServico.CONCLUIDA, 0L)));
        lblContadorCancelada.setText(String.valueOf(contadores.getOrDefault(StatusOrdemServico.CANCELADA, 0L)));

        tabelaUrgentes.setItems(FXCollections.observableArrayList(resumo.ordensUrgentes()));
        tabelaDecisoes.setItems(FXCollections.observableArrayList(resumo.decisoesRecentesWeb()));

        atualizarIndicadorConexao(resumo.online());
        String horario = FORMATADOR_HORA.format(Instant.now());
        lblResumoTopo.setText("Total de OS no SQLite: " + resumo.totalOrdens()
                + " | Outbox pendente: " + resumo.eventosOutboxPendentes()
                + " | Ultima leitura: " + horario);

        if (onAtualizarOutbox != null) {
            onAtualizarOutbox.run();
        }
    }

    /**
     * Interrompe o temporizador de atualizacao automatica ao sair da tela de dashboard.
     */
    public void pararAtualizacaoAutomatica() {
        if (atualizadorPeriodico != null) {
            atualizadorPeriodico.stop();
        }
    }

    private void iniciarAtualizacaoAutomatica() {
        pararAtualizacaoAutomatica();
        atualizadorPeriodico = new Timeline(new KeyFrame(Duration.seconds(5), e -> atualizarDashboard()));
        atualizadorPeriodico.setCycleCount(Animation.INDEFINITE);
        atualizadorPeriodico.play();
    }

    private void atualizarIndicadorConexao(boolean online) {
        lblIndicadorConexao.getStyleClass().removeAll("indicador-online", "indicador-offline");
        if (online) {
            lblIndicadorConexao.setText("ONLINE — API Conectada");
            lblIndicadorConexao.getStyleClass().add("indicador-online");
        } else {
            lblIndicadorConexao.setText("OFFLINE — SQLite Local");
            lblIndicadorConexao.getStyleClass().add("indicador-offline");
        }
    }
}
