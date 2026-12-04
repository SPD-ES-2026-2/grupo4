package br.ufg.inf.ordemsync.desktop.controller;

import br.ufg.inf.ordemsync.desktop.servico.OrdemServicoDesktopService;
import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.PrioridadeOS;
import br.ufg.inf.ordemsync.orm.StatusOrdemServico;
import br.ufg.inf.ordemsync.orm.Tecnico;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Controlador JavaFX da tela principal de Ordens de Servico no modo offline-first,
 * oferecendo listagem filtravel por status e protocolo, formulario de criacao/edicao
 * com validacao de maquina de estados e acesso ao modal de {@link br.ufg.inf.ordemsync.orm.LaudoTecnico} 1:1.
 */
public class OrdemServicoController {

    @FXML
    private ComboBox<StatusOrdemServico> comboFiltroStatus;

    @FXML
    private TextField campoBuscaProtocolo;

    @FXML
    private TableView<OrdemServico> tabelaOrdens;

    @FXML
    private TableColumn<OrdemServico, String> colunaProtocolo;

    @FXML
    private TableColumn<OrdemServico, String> colunaCliente;

    @FXML
    private TableColumn<OrdemServico, String> colunaAtivo;

    @FXML
    private TableColumn<OrdemServico, String> colunaPrioridade;

    @FXML
    private TableColumn<OrdemServico, StatusOrdemServico> colunaStatus;

    @FXML
    private Label rotuloProtocolo;

    @FXML
    private ComboBox<Cliente> comboCliente;

    @FXML
    private ComboBox<Ativo> comboAtivo;

    @FXML
    private ComboBox<Tecnico> comboTecnico;

    @FXML
    private ComboBox<PrioridadeOS> comboPrioridade;

    @FXML
    private ComboBox<StatusOrdemServico> comboStatus;

    @FXML
    private TextField campoTitulo;

    @FXML
    private TextArea campoProblemaRelatado;

    @FXML
    private TextField campoValorEstimado;

    @FXML
    private TextField campoObservacoes;

    @FXML
    private Button btnLaudo;

    @FXML
    private Button btnExcluir;

    @FXML
    private Label rotuloFeedback;

    private final ObservableList<OrdemServico> itensTabela = FXCollections.observableArrayList();
    private final ObservableList<Cliente> clientesDisponiveis = FXCollections.observableArrayList();
    private final ObservableList<Ativo> ativosDoCliente = FXCollections.observableArrayList();
    private final ObservableList<Tecnico> tecnicosDisponiveis = FXCollections.observableArrayList();

    private OrdemServicoDesktopService ordemService;
    private Runnable aoAlterarDados;
    private OrdemServico ordemSelecionada;

    /**
     * Construtor padrao instanciado pelo {@code FXMLLoader}.
     */
    public OrdemServicoController() {
    }

    /**
     * Inicializa colunas da tabela, badges de status, conversores de combos e filtros apos o FXML.
     */
    @FXML
    public void initialize() {
        colunaProtocolo.setCellValueFactory(
                celula -> new SimpleStringProperty(celula.getValue().getProtocolo()));
        colunaCliente.setCellValueFactory(celula -> {
            Cliente cliente = celula.getValue().getCliente();
            return new SimpleStringProperty(cliente != null ? cliente.getNome() : "-");
        });
        colunaAtivo.setCellValueFactory(celula -> {
            Ativo ativo = celula.getValue().getAtivo();
            String texto = ativo != null ? ativo.getMarca() + " " + ativo.getModelo() : "-";
            return new SimpleStringProperty(texto);
        });
        colunaPrioridade.setCellValueFactory(celula -> {
            PrioridadeOS prioridade = celula.getValue().getPrioridade();
            return new SimpleStringProperty(prioridade != null ? prioridade.getDescricao() : "-");
        });
        colunaStatus.setCellValueFactory(
                celula -> new SimpleObjectProperty<>(celula.getValue().getStatus()));
        colunaStatus.setCellFactory(coluna -> new TableCell<>() {
            @Override
            protected void updateItem(StatusOrdemServico status, boolean vazio) {
                super.updateItem(status, vazio);
                if (vazio || status == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label badge = new Label(status.getDescricao());
                badge.getStyleClass().add(obterClasseCssStatus(status));
                setGraphic(badge);
                setText(null);
            }
        });

        tabelaOrdens.setItems(itensTabela);
        tabelaOrdens.getSelectionModel().selectedItemProperty().addListener(
                (obs, anterior, atual) -> preencherFormulario(atual));

        List<StatusOrdemServico> opcoesFiltro = new ArrayList<>();
        opcoesFiltro.add(null);
        opcoesFiltro.addAll(List.of(StatusOrdemServico.values()));
        comboFiltroStatus.setItems(FXCollections.observableArrayList(opcoesFiltro));
        comboFiltroStatus.setConverter(new StringConverter<>() {
            @Override
            public String toString(StatusOrdemServico status) {
                return status == null ? "Todos os status" : status.getDescricao();
            }

            @Override
            public StatusOrdemServico fromString(String s) {
                return null;
            }
        });
        comboFiltroStatus.valueProperty().addListener((obs, ant, atual) -> recarregarTabela());
        campoBuscaProtocolo.textProperty().addListener((obs, ant, atual) -> recarregarTabela());

        configurarConversoresFormulario();

        comboCliente.valueProperty().addListener((obs, anterior, atual) -> {
            if (ordemService != null && atual != null && atual.getId() != null) {
                ativosDoCliente.setAll(ordemService.listarAtivosPorCliente(atual.getId()));
            } else {
                ativosDoCliente.clear();
            }
        });

        btnLaudo.setDisable(true);
        btnExcluir.setDisable(true);
    }

    /**
     * Injeta o servico de ordens de servico e o callback de atualizacao do contador do outbox.
     *
     * @param ordemService   servico transacional de ordens de servico
     * @param aoAlterarDados callback disparado apos gravacoes no outbox
     */
    public void configurar(OrdemServicoDesktopService ordemService, Runnable aoAlterarDados) {
        this.ordemService = ordemService;
        this.aoAlterarDados = aoAlterarDados;
        recarregarReferencias();
        recarregarTabela();
        novaOrdem();
    }

    /**
     * Limpa o formulario para abrir uma nova ordem de servico.
     */
    @FXML
    public void novaOrdem() {
        ordemSelecionada = null;
        tabelaOrdens.getSelectionModel().clearSelection();
        rotuloProtocolo.setText("Gerado automaticamente (OS-2026-NNNN)");
        comboCliente.getSelectionModel().clearSelection();
        ativosDoCliente.clear();
        comboAtivo.getSelectionModel().clearSelection();
        comboTecnico.getSelectionModel().clearSelection();
        comboPrioridade.setValue(PrioridadeOS.NORMAL);
        comboStatus.setItems(FXCollections.observableArrayList(StatusOrdemServico.ABERTA));
        comboStatus.setValue(StatusOrdemServico.ABERTA);
        campoTitulo.clear();
        campoProblemaRelatado.clear();
        campoValorEstimado.setText("0.00");
        campoObservacoes.clear();
        btnLaudo.setDisable(true);
        btnExcluir.setDisable(true);
        limparFeedback();
    }

    /**
     * Salva uma nova ordem de servico ou atualiza a ordem selecionada gravando atomicamente no outbox.
     */
    @FXML
    public void salvarOrdem() {
        try {
            Double valorEstimado = interpretarValorMonetario(campoValorEstimado.getText());
            if (ordemSelecionada == null) {
                OrdemServico nova = new OrdemServico(
                        comboCliente.getValue(),
                        comboAtivo.getValue(),
                        comboTecnico.getValue(),
                        comboPrioridade.getValue(),
                        campoTitulo.getText(),
                        campoProblemaRelatado.getText(),
                        campoObservacoes.getText(),
                        valorEstimado);
                OrdemServico salva = ordemService.abrirOrdem(nova);
                recarregarTabela();
                notificarAlteracao();
                selecionarOrdemNaTabela(salva.getId());
                exibirSucesso("OS " + salva.getProtocolo() + " aberta e gravada atomicamente no outbox.");
            } else {
                ordemSelecionada.setCliente(comboCliente.getValue());
                ordemSelecionada.setAtivo(comboAtivo.getValue());
                ordemSelecionada.setTecnico(comboTecnico.getValue());
                ordemSelecionada.setPrioridade(comboPrioridade.getValue());
                ordemSelecionada.setStatus(comboStatus.getValue());
                ordemSelecionada.setTitulo(campoTitulo.getText());
                ordemSelecionada.setProblemaRelatado(campoProblemaRelatado.getText());
                ordemSelecionada.setObservacoes(campoObservacoes.getText());
                ordemSelecionada.setValorEstimado(valorEstimado);

                OrdemServico atualizada = ordemService.atualizarOrdem(ordemSelecionada);
                recarregarTabela();
                notificarAlteracao();
                selecionarOrdemNaTabela(atualizada.getId());
                exibirSucesso("OS " + atualizada.getProtocolo() + " atualizada e evento enfileirado.");
            }
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    /**
     * Abre o modal dedicado para emissao ou edicao do laudo tecnico 1:1 da ordem selecionada.
     */
    @FXML
    public void abrirModalLaudo() {
        if (ordemSelecionada == null || ordemSelecionada.getId() == null) {
            exibirErro("Selecione uma ordem de servico para editar o laudo tecnico.");
            return;
        }
        try {
            URL url = Objects.requireNonNull(
                    getClass().getResource("/br/ufg/inf/ordemsync/desktop/laudo_tecnico_modal.fxml"),
                    "Arquivo laudo_tecnico_modal.fxml nao encontrado");
            FXMLLoader carregador = new FXMLLoader(url);
            Parent raiz = carregador.load();

            Stage modal = new Stage();
            modal.initModality(Modality.APPLICATION_MODAL);
            if (tabelaOrdens.getScene() != null) {
                modal.initOwner(tabelaOrdens.getScene().getWindow());
            }
            modal.setTitle("Laudo Tecnico 1:1 — " + ordemSelecionada.getProtocolo());

            Scene cena = new Scene(raiz);
            URL cssUrl = getClass().getResource("/br/ufg/inf/ordemsync/desktop/estilo.css");
            if (cssUrl != null) {
                cena.getStylesheets().add(cssUrl.toExternalForm());
            }
            modal.setScene(cena);

            LaudoTecnicoModalController controlador = carregador.getController();
            controlador.configurar(ordemService, ordemSelecionada, modal, () -> {
                recarregarTabela();
                notificarAlteracao();
                exibirSucesso("Laudo tecnico 1:1 salvo e sincronizacao enfileirada no outbox.");
            });

            modal.showAndWait();
        } catch (IOException e) {
            exibirErro("Nao foi possivel abrir o modal de laudo tecnico.");
        }
    }

    /**
     * Remove a ordem de servico selecionada e grava o evento de exclusao no outbox.
     */
    @FXML
    public void excluirOrdem() {
        if (ordemSelecionada == null || ordemSelecionada.getId() == null) {
            exibirErro("Selecione uma ordem de servico para excluir.");
            return;
        }
        try {
            String protocolo = ordemSelecionada.getProtocolo();
            ordemService.removerOrdem(ordemSelecionada.getId());
            recarregarTabela();
            notificarAlteracao();
            novaOrdem();
            exibirSucesso("OS " + protocolo + " removida e exclusao registrada no outbox.");
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    private void configurarConversoresFormulario() {
        comboCliente.setItems(clientesDisponiveis);
        comboCliente.setConverter(new StringConverter<>() {
            @Override
            public String toString(Cliente c) {
                return c == null ? "" : c.getNome() + " (" + c.getDocumento() + ")";
            }

            @Override
            public Cliente fromString(String s) {
                return null;
            }
        });

        comboAtivo.setItems(ativosDoCliente);
        comboAtivo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Ativo a) {
                return a == null ? "" : a.getMarca() + " " + a.getModelo() + " [" + a.getIdentificadorUnico() + "]";
            }

            @Override
            public Ativo fromString(String s) {
                return null;
            }
        });

        comboTecnico.setItems(tecnicosDisponiveis);
        comboTecnico.setConverter(new StringConverter<>() {
            @Override
            public String toString(Tecnico t) {
                return t == null ? "Nao atribuido" : t.getNome() + " (" + t.getEspecialidade() + ")";
            }

            @Override
            public Tecnico fromString(String s) {
                return null;
            }
        });

        comboPrioridade.setItems(FXCollections.observableArrayList(PrioridadeOS.values()));
        comboPrioridade.setConverter(new StringConverter<>() {
            @Override
            public String toString(PrioridadeOS p) {
                return p == null ? "" : p.getDescricao();
            }

            @Override
            public PrioridadeOS fromString(String s) {
                return null;
            }
        });

        comboStatus.setConverter(new StringConverter<>() {
            @Override
            public String toString(StatusOrdemServico s) {
                return s == null ? "" : s.getDescricao();
            }

            @Override
            public StatusOrdemServico fromString(String s) {
                return null;
            }
        });
    }

    private void recarregarReferencias() {
        if (ordemService == null) {
            return;
        }
        clientesDisponiveis.setAll(ordemService.listarClientesDisponiveis());
        List<Tecnico> tecnicosComVazio = new ArrayList<>();
        tecnicosComVazio.add(null);
        tecnicosComVazio.addAll(ordemService.listarTecnicosAtivos());
        tecnicosDisponiveis.setAll(tecnicosComVazio);
    }

    private void recarregarTabela() {
        if (ordemService == null) {
            return;
        }
        List<OrdemServico> ordens = ordemService.listar(
                comboFiltroStatus.getValue(), campoBuscaProtocolo.getText());
        itensTabela.setAll(ordens);
    }

    private void preencherFormulario(OrdemServico ordem) {
        ordemSelecionada = ordem;
        if (ordem == null) {
            btnLaudo.setDisable(true);
            btnExcluir.setDisable(true);
            return;
        }
        rotuloProtocolo.setText(ordem.getProtocolo());
        selecionarClientePorId(ordem.getCliente());
        selecionarAtivoPorId(ordem.getAtivo());
        selecionarTecnicoPorId(ordem.getTecnico());
        comboPrioridade.setValue(ordem.getPrioridade());

        List<StatusOrdemServico> statusDisponiveis = new ArrayList<>();
        StatusOrdemServico atual = ordem.getStatus();
        statusDisponiveis.add(atual);
        statusDisponiveis.addAll(atual.obterProximosStatusPermitidos());
        comboStatus.setItems(FXCollections.observableArrayList(statusDisponiveis));
        comboStatus.setValue(atual);

        campoTitulo.setText(ordem.getTitulo());
        campoProblemaRelatado.setText(ordem.getProblemaRelatado());
        double valor = ordem.getValorEstimado() != null ? ordem.getValorEstimado() : 0.0;
        campoValorEstimado.setText(String.format(Locale.ROOT, "%.2f", valor));
        campoObservacoes.setText(ordem.getObservacoes() != null ? ordem.getObservacoes() : "");

        boolean temLaudo = ordemService.buscarLaudoPorOrdemId(ordem.getId()).isPresent();
        btnLaudo.setText(temLaudo ? "Editar Laudo 1:1" : "Emitir Laudo 1:1");
        btnLaudo.setDisable(false);
        btnExcluir.setDisable(false);
        limparFeedback();
    }

    private void selecionarOrdemNaTabela(Integer idOrdem) {
        if (idOrdem == null) {
            return;
        }
        for (OrdemServico item : itensTabela) {
            if (idOrdem.equals(item.getId())) {
                tabelaOrdens.getSelectionModel().select(item);
                return;
            }
        }
    }

    private void selecionarClientePorId(Cliente alvo) {
        if (alvo == null || alvo.getId() == null) {
            comboCliente.getSelectionModel().clearSelection();
            return;
        }
        for (Cliente item : clientesDisponiveis) {
            if (alvo.getId().equals(item.getId())) {
                comboCliente.setValue(item);
                return;
            }
        }
        comboCliente.setValue(alvo);
    }

    private void selecionarAtivoPorId(Ativo alvo) {
        if (alvo == null || alvo.getId() == null) {
            comboAtivo.getSelectionModel().clearSelection();
            return;
        }
        for (Ativo item : ativosDoCliente) {
            if (alvo.getId().equals(item.getId())) {
                comboAtivo.setValue(item);
                return;
            }
        }
        comboAtivo.setValue(alvo);
    }

    private void selecionarTecnicoPorId(Tecnico alvo) {
        if (alvo == null || alvo.getId() == null) {
            comboTecnico.setValue(null);
            return;
        }
        for (Tecnico item : tecnicosDisponiveis) {
            if (item != null && alvo.getId().equals(item.getId())) {
                comboTecnico.setValue(item);
                return;
            }
        }
        comboTecnico.setValue(alvo);
    }

    private Double interpretarValorMonetario(String texto) {
        if (texto == null || texto.isBlank()) {
            return 0.0;
        }
        String normalizado = texto.trim().replace("R$", "").replace(" ", "").replace(",", ".");
        try {
            return Double.parseDouble(normalizado);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Informe um valor estimado numerico valido (ex.: 250.00).");
        }
    }

    private String obterClasseCssStatus(StatusOrdemServico status) {
        return switch (status) {
            case ABERTA -> "badge-aberta";
            case EM_DIAGNOSTICO -> "badge-em-diagnostico";
            case AGUARDANDO_APROVACAO -> "badge-aguardando-aprovacao";
            case EM_EXECUCAO -> "badge-em-execucao";
            case CONCLUIDA -> "badge-concluida";
            case CANCELADA -> "badge-cancelada";
        };
    }

    private void notificarAlteracao() {
        if (aoAlterarDados != null) {
            aoAlterarDados.run();
        }
    }

    private void exibirSucesso(String mensagem) {
        rotuloFeedback.getStyleClass().removeAll("feedback-erro", "feedback-sucesso");
        rotuloFeedback.getStyleClass().add("feedback-sucesso");
        rotuloFeedback.setText(mensagem);
    }

    private void exibirErro(String mensagem) {
        rotuloFeedback.getStyleClass().removeAll("feedback-erro", "feedback-sucesso");
        rotuloFeedback.getStyleClass().add("feedback-erro");
        rotuloFeedback.setText(mensagem);
    }

    private void limparFeedback() {
        rotuloFeedback.getStyleClass().removeAll("feedback-erro", "feedback-sucesso");
        rotuloFeedback.setText("");
    }
}
