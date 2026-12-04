package br.ufg.inf.ordemsync.desktop.controller;

import br.ufg.inf.ordemsync.desktop.servico.ExportadorOSService;
import br.ufg.inf.ordemsync.desktop.servico.OrdemServicoDesktopService;
import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.CatalogoItem;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ItemOrdemServico;
import br.ufg.inf.ordemsync.orm.LaudoTecnico;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.PrioridadeOS;
import br.ufg.inf.ordemsync.orm.StatusOrdemServico;
import br.ufg.inf.ordemsync.orm.Tecnico;
import br.ufg.inf.ordemsync.orm.TipoCatalogoItem;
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
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Controlador JavaFX da tela principal de Ordens de Servico no modo offline-first,
 * oferecendo listagem filtravel, gestao de itens N:M com totalizacao em tempo real,
 * exportacao completa em JSON e XML via {@link FileChooser}, formulario de criacao/edicao
 * com maquina de estados e acesso ao modal de {@link LaudoTecnico} 1:1.
 */
public class OrdemServicoController {

    private static final NumberFormat FORMATO_BRL = NumberFormat.getCurrencyInstance(Locale.of("pt", "BR"));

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
    private TableColumn<OrdemServico, String> colunaValorTotal;

    @FXML
    private TableColumn<OrdemServico, StatusOrdemServico> colunaStatus;

    @FXML
    private Button btnExportarJson;

    @FXML
    private Button btnExportarXml;

    @FXML
    private ComboBox<CatalogoItem> comboCatalogoItem;

    @FXML
    private TextField campoItemQuantidade;

    @FXML
    private TextField campoItemValorUnitario;

    @FXML
    private TextField campoItemDesconto;

    @FXML
    private Label rotuloPreviaSubtotal;

    @FXML
    private Button btnAdicionarItem;

    @FXML
    private Button btnRemoverItem;

    @FXML
    private TableView<ItemOrdemServico> tabelaItens;

    @FXML
    private TableColumn<ItemOrdemServico, String> colunaItemCodigo;

    @FXML
    private TableColumn<ItemOrdemServico, String> colunaItemNome;

    @FXML
    private TableColumn<ItemOrdemServico, String> colunaItemTipo;

    @FXML
    private TableColumn<ItemOrdemServico, String> colunaItemQtd;

    @FXML
    private TableColumn<ItemOrdemServico, String> colunaItemUnitario;

    @FXML
    private TableColumn<ItemOrdemServico, String> colunaItemDesconto;

    @FXML
    private TableColumn<ItemOrdemServico, String> colunaItemSubtotal;

    @FXML
    private Label rotuloTotalPecas;

    @FXML
    private Label rotuloTotalServicos;

    @FXML
    private Label rotuloTotalGeral;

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
    private final ObservableList<ItemOrdemServico> itensOrcamento = FXCollections.observableArrayList();
    private final ObservableList<CatalogoItem> catalogoDisponivel = FXCollections.observableArrayList();
    private final ObservableList<Cliente> clientesDisponiveis = FXCollections.observableArrayList();
    private final ObservableList<Ativo> ativosDoCliente = FXCollections.observableArrayList();
    private final ObservableList<Tecnico> tecnicosDisponiveis = FXCollections.observableArrayList();

    private OrdemServicoDesktopService ordemService;
    private ExportadorOSService exportadorService;
    private Runnable aoAlterarDados;
    private OrdemServico ordemSelecionada;

    /**
     * Construtor padrao instanciado pelo {@code FXMLLoader}.
     */
    public OrdemServicoController() {
    }

    /**
     * Inicializa colunas das tabelas de OS e itens N:M, badges de status, conversores e listeners em tempo real.
     */
    @FXML
    public void initialize() {
        configurarTabelaOrdens();
        configurarTabelaItens();
        configurarFiltros();
        configurarConversoresFormulario();
        configurarListenersOrcamento();

        comboCliente.valueProperty().addListener((obs, anterior, atual) -> {
            if (ordemService != null && atual != null && atual.getId() != null) {
                ativosDoCliente.setAll(ordemService.listarAtivosPorCliente(atual.getId()));
            } else {
                ativosDoCliente.clear();
            }
        });

        definirControlesOrdemSelecionada(false);
    }

    /**
     * Injeta os servicos de ordens de servico e exportacao JSON/XML, alem do callback do outbox.
     *
     * @param ordemService      servico transacional de ordens de servico
     * @param exportadorService servico de exportacao JSON e XML
     * @param aoAlterarDados    callback disparado apos gravacoes no outbox
     */
    public void configurar(
            OrdemServicoDesktopService ordemService,
            ExportadorOSService exportadorService,
            Runnable aoAlterarDados) {
        this.ordemService = ordemService;
        this.exportadorService = exportadorService != null ? exportadorService : new ExportadorOSService();
        this.aoAlterarDados = aoAlterarDados;
        recarregarReferencias();
        recarregarTabela();
        novaOrdem();
    }

    /**
     * Sobrecarga de compatibilidade inicializando um {@link ExportadorOSService} padrao.
     *
     * @param ordemService   servico transacional de ordens de servico
     * @param aoAlterarDados callback disparado apos gravacoes no outbox
     */
    public void configurar(OrdemServicoDesktopService ordemService, Runnable aoAlterarDados) {
        configurar(ordemService, new ExportadorOSService(), aoAlterarDados);
    }

    /**
     * Limpa o formulario para abrir uma nova ordem de servico.
     */
    @FXML
    public void novaOrdem() {
        ordemSelecionada = null;
        tabelaOrdens.getSelectionModel().clearSelection();
        itensOrcamento.clear();
        atualizarResumoTotaisOrcamento();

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
        definirControlesOrdemSelecionada(false);
        limparFeedback();
    }

    /**
     * Salva uma nova ordem de servico ou atualiza a ordem selecionada gravando atomicamente no outbox.
     */
    @FXML
    public void salvarOrdem() {
        try {
            Double valorEstimado = interpretarValorMonetario(campoValorEstimado.getText(), "valor estimado");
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
     * Adiciona um item do catalogo a ordem selecionada (N:M), recalculando os totais em tempo real.
     */
    @FXML
    public void adicionarItemOrcamento() {
        if (ordemSelecionada == null || ordemSelecionada.getId() == null) {
            exibirErro("Salve ou selecione uma ordem de servico antes de incluir itens de orcamento.");
            return;
        }
        CatalogoItem itemCatalogo = comboCatalogoItem.getValue();
        if (itemCatalogo == null || itemCatalogo.getId() == null) {
            exibirErro("Selecione uma peca ou servico do catalogo.");
            return;
        }
        try {
            double qtd = interpretarValorMonetario(campoItemQuantidade.getText(), "quantidade");
            double unitario = interpretarValorMonetario(campoItemValorUnitario.getText(), "valor unitario");
            double desconto = interpretarValorMonetario(campoItemDesconto.getText(), "desconto");

            Integer idOs = ordemSelecionada.getId();
            ordemService.adicionarItem(idOs, itemCatalogo.getId(), qtd, unitario, desconto);
            recarregarTabela();
            notificarAlteracao();
            selecionarOrdemNaTabela(idOs);
            campoItemQuantidade.setText("1");
            campoItemDesconto.setText("0.00");
            atualizarPreviaSubtotal();
            exibirSucesso("Item " + itemCatalogo.getCodigo() + " adicionado e total da OS recalculado.");
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    /**
     * Remove o item de orcamento selecionado na tabela N:M e recalcula o total da OS em tempo real.
     */
    @FXML
    public void removerItemOrcamento() {
        ItemOrdemServico selecionado = tabelaItens.getSelectionModel().getSelectedItem();
        if (selecionado == null || selecionado.getId() == null) {
            exibirErro("Selecione um item na tabela de orcamento para remover.");
            return;
        }
        try {
            Integer idOs = ordemSelecionada != null ? ordemSelecionada.getId() : null;
            ordemService.removerItem(selecionado.getId());
            recarregarTabela();
            notificarAlteracao();
            if (idOs != null) {
                selecionarOrdemNaTabela(idOs);
            }
            exibirSucesso("Item removido do orcamento e valor total atualizado.");
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    /**
     * Exporta a ordem de servico selecionada (com laudo e itens N:M) para arquivo JSON via {@link FileChooser}.
     */
    @FXML
    public void exportarJson() {
        exportarArquivo(false);
    }

    /**
     * Exporta a ordem de servico selecionada (com laudo e itens N:M) para arquivo XML via {@link FileChooser}.
     */
    @FXML
    public void exportarXml() {
        exportarArquivo(true);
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

    private void exportarArquivo(boolean formatoXml) {
        if (ordemSelecionada == null || ordemSelecionada.getId() == null) {
            exibirErro("Selecione uma ordem de servico antes de exportar.");
            return;
        }
        FileChooser seletor = new FileChooser();
        String extensao = formatoXml ? ".xml" : ".json";
        seletor.setTitle(formatoXml ? "Exportar Ordem de Servico em XML" : "Exportar Ordem de Servico em JSON");
        seletor.setInitialFileName(ordemSelecionada.getProtocolo() + extensao);
        seletor.getExtensionFilters().add(formatoXml
                ? new FileChooser.ExtensionFilter("Arquivos XML (*.xml)", "*.xml")
                : new FileChooser.ExtensionFilter("Arquivos JSON (*.json)", "*.json"));

        Window janela = tabelaOrdens.getScene() != null ? tabelaOrdens.getScene().getWindow() : null;
        File destino = seletor.showSaveDialog(janela);
        if (destino == null) {
            return;
        }
        try {
            OrdemServico atualizada = ordemService.buscarPorId(ordemSelecionada.getId()).orElse(ordemSelecionada);
            LaudoTecnico laudo = ordemService.buscarLaudoPorOrdemId(atualizada.getId()).orElse(null);
            List<ItemOrdemServico> itens = ordemService.listarItensPorOrdemId(atualizada.getId());
            if (formatoXml) {
                exportadorService.exportarParaXml(atualizada, laudo, itens, destino.toPath());
            } else {
                exportadorService.exportarParaJson(atualizada, laudo, itens, destino.toPath());
            }
            exibirSucesso("OS " + atualizada.getProtocolo() + " exportada com sucesso para " + destino.getName() + ".");
        } catch (RuntimeException e) {
            exibirErro("Falha ao exportar ordem de servico: " + e.getMessage());
        }
    }

    private void configurarTabelaOrdens() {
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
        colunaValorTotal.setCellValueFactory(celula -> {
            Double total = celula.getValue().getValorTotal();
            double valorExibido = (total != null && total > 0.0)
                    ? total
                    : (celula.getValue().getValorEstimado() != null ? celula.getValue().getValorEstimado() : 0.0);
            return new SimpleStringProperty(FORMATO_BRL.format(valorExibido));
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
    }

    private void configurarTabelaItens() {
        colunaItemCodigo.setCellValueFactory(c -> {
            CatalogoItem cat = c.getValue().getCatalogoItem();
            return new SimpleStringProperty(cat != null ? cat.getCodigo() : "-");
        });
        colunaItemNome.setCellValueFactory(c -> {
            CatalogoItem cat = c.getValue().getCatalogoItem();
            return new SimpleStringProperty(cat != null ? cat.getNome() : "-");
        });
        colunaItemTipo.setCellValueFactory(c -> {
            CatalogoItem cat = c.getValue().getCatalogoItem();
            return new SimpleStringProperty(
                    cat != null && cat.getTipo() != null ? cat.getTipo().getDescricao() : "-");
        });
        colunaItemQtd.setCellValueFactory(c -> {
            Double qtd = c.getValue().getQuantidade();
            return new SimpleStringProperty(qtd != null ? String.format(Locale.ROOT, "%.2f", qtd) : "0");
        });
        colunaItemUnitario.setCellValueFactory(c -> {
            Double unit = c.getValue().getValorUnitario();
            return new SimpleStringProperty(FORMATO_BRL.format(unit != null ? unit : 0.0));
        });
        colunaItemDesconto.setCellValueFactory(c -> {
            Double desc = c.getValue().getDesconto();
            return new SimpleStringProperty(FORMATO_BRL.format(desc != null ? desc : 0.0));
        });
        colunaItemSubtotal.setCellValueFactory(c -> {
            Double sub = c.getValue().getSubtotal();
            return new SimpleStringProperty(FORMATO_BRL.format(sub != null ? sub : 0.0));
        });

        tabelaItens.setItems(itensOrcamento);
        tabelaItens.getSelectionModel().selectedItemProperty().addListener(
                (obs, ant, atual) -> btnRemoverItem.setDisable(atual == null));
    }

    private void configurarFiltros() {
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

        comboCatalogoItem.setItems(catalogoDisponivel);
        comboCatalogoItem.setConverter(new StringConverter<>() {
            @Override
            public String toString(CatalogoItem item) {
                if (item == null) {
                    return "";
                }
                String tipo = item.getTipo() != null ? item.getTipo().getDescricao() : "";
                return item.getCodigo() + " - " + item.getNome() + " [" + tipo + " | "
                        + FORMATO_BRL.format(item.getValorUnitarioPadrao() != null ? item.getValorUnitarioPadrao() : 0.0)
                        + "]";
            }

            @Override
            public CatalogoItem fromString(String s) {
                return null;
            }
        });
    }

    private void configurarListenersOrcamento() {
        comboCatalogoItem.valueProperty().addListener((obs, anterior, atual) -> {
            if (atual != null && atual.getValorUnitarioPadrao() != null) {
                campoItemValorUnitario.setText(String.format(Locale.ROOT, "%.2f", atual.getValorUnitarioPadrao()));
            }
            atualizarPreviaSubtotal();
        });
        campoItemQuantidade.textProperty().addListener((obs, ant, atual) -> atualizarPreviaSubtotal());
        campoItemValorUnitario.textProperty().addListener((obs, ant, atual) -> atualizarPreviaSubtotal());
        campoItemDesconto.textProperty().addListener((obs, ant, atual) -> atualizarPreviaSubtotal());
    }

    private void atualizarPreviaSubtotal() {
        try {
            double qtd = interpretarValorSilencioso(campoItemQuantidade.getText());
            double unit = interpretarValorSilencioso(campoItemValorUnitario.getText());
            double desc = interpretarValorSilencioso(campoItemDesconto.getText());
            BigDecimal sub = BigDecimal.valueOf(qtd)
                    .multiply(BigDecimal.valueOf(unit))
                    .subtract(BigDecimal.valueOf(desc));
            if (sub.compareTo(BigDecimal.ZERO) < 0) {
                sub = BigDecimal.ZERO;
            }
            rotuloPreviaSubtotal.setText(FORMATO_BRL.format(sub.setScale(2, RoundingMode.HALF_UP).doubleValue()));
        } catch (RuntimeException ignored) {
            rotuloPreviaSubtotal.setText("R$ 0,00");
        }
    }

    private void atualizarResumoTotaisOrcamento() {
        BigDecimal totalPecas = BigDecimal.ZERO;
        BigDecimal totalServicos = BigDecimal.ZERO;
        for (ItemOrdemServico item : itensOrcamento) {
            BigDecimal sub = BigDecimal.valueOf(item.getSubtotal() != null ? item.getSubtotal() : 0.0);
            if (item.getCatalogoItem() != null && item.getCatalogoItem().getTipo() == TipoCatalogoItem.SERVICO) {
                totalServicos = totalServicos.add(sub);
            } else {
                totalPecas = totalPecas.add(sub);
            }
        }
        BigDecimal totalGeral = totalPecas.add(totalServicos);
        rotuloTotalPecas.setText("Pecas: " + FORMATO_BRL.format(totalPecas.doubleValue()));
        rotuloTotalServicos.setText("Servicos: " + FORMATO_BRL.format(totalServicos.doubleValue()));
        rotuloTotalGeral.setText("Total OS: " + FORMATO_BRL.format(totalGeral.doubleValue()));
    }

    private void definirControlesOrdemSelecionada(boolean habilitado) {
        btnLaudo.setDisable(!habilitado);
        btnExcluir.setDisable(!habilitado);
        btnExportarJson.setDisable(!habilitado);
        btnExportarXml.setDisable(!habilitado);
        btnAdicionarItem.setDisable(!habilitado);
        btnRemoverItem.setDisable(true);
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
        catalogoDisponivel.setAll(ordemService.listarCatalogoDisponivel());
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
            itensOrcamento.clear();
            atualizarResumoTotaisOrcamento();
            definirControlesOrdemSelecionada(false);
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

        itensOrcamento.setAll(ordemService.listarItensPorOrdemId(ordem.getId()));
        atualizarResumoTotaisOrcamento();

        boolean temLaudo = ordemService.buscarLaudoPorOrdemId(ordem.getId()).isPresent();
        btnLaudo.setText(temLaudo ? "Editar Laudo 1:1" : "Emitir Laudo 1:1");
        definirControlesOrdemSelecionada(true);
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

    private Double interpretarValorMonetario(String texto, String nomeCampo) {
        if (texto == null || texto.isBlank()) {
            return 0.0;
        }
        String normalizado = texto.trim().replace("R$", "").replace(" ", "").replace(",", ".");
        try {
            return Double.parseDouble(normalizado);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Informe um " + nomeCampo + " numerico valido (ex.: 250.00).");
        }
    }

    private double interpretarValorSilencioso(String texto) {
        if (texto == null || texto.isBlank()) {
            return 0.0;
        }
        String normalizado = texto.trim().replace("R$", "").replace(" ", "").replace(",", ".");
        return Double.parseDouble(normalizado);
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
