package br.ufg.inf.ordemsync.desktop.controller;

import br.ufg.inf.ordemsync.desktop.servico.CatalogoDesktopService;
import br.ufg.inf.ordemsync.orm.CatalogoItem;
import br.ufg.inf.ordemsync.orm.TipoCatalogoItem;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Controlador JavaFX da tela de Catalogo de Pecas e Servicos no modo offline-first,
 * permitindo cadastro, filtragem por tipo e pesquisa textual com gravacao no Outbox.
 */
public class CatalogoController {

    private static final NumberFormat FORMATO_BRL = NumberFormat.getCurrencyInstance(Locale.of("pt", "BR"));

    @FXML
    private ComboBox<TipoCatalogoItem> comboFiltroTipo;

    @FXML
    private TextField campoBusca;

    @FXML
    private TableView<CatalogoItem> tabelaCatalogo;

    @FXML
    private TableColumn<CatalogoItem, String> colunaCodigo;

    @FXML
    private TableColumn<CatalogoItem, String> colunaNome;

    @FXML
    private TableColumn<CatalogoItem, String> colunaTipo;

    @FXML
    private TableColumn<CatalogoItem, String> colunaUnidade;

    @FXML
    private TableColumn<CatalogoItem, String> colunaValor;

    @FXML
    private TableColumn<CatalogoItem, String> colunaEstoque;

    @FXML
    private TextField campoCodigo;

    @FXML
    private TextField campoNome;

    @FXML
    private ComboBox<TipoCatalogoItem> comboTipo;

    @FXML
    private TextField campoUnidadeMedida;

    @FXML
    private TextField campoValorUnitario;

    @FXML
    private TextField campoEstoqueAtual;

    @FXML
    private Button btnExcluir;

    @FXML
    private Label rotuloFeedback;

    private final ObservableList<CatalogoItem> itensTabela = FXCollections.observableArrayList();
    private CatalogoDesktopService catalogoService;
    private Runnable aoAlterarDados;
    private CatalogoItem itemSelecionado;

    /**
     * Construtor padrao instanciado pelo {@code FXMLLoader}.
     */
    public CatalogoController() {
    }

    /**
     * Configura colunas, conversores de tipo e listeners de filtro apos o carregamento do FXML.
     */
    @FXML
    public void initialize() {
        colunaCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigo()));
        colunaNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNome()));
        colunaTipo.setCellValueFactory(c -> {
            TipoCatalogoItem tipo = c.getValue().getTipo();
            return new SimpleStringProperty(tipo != null ? tipo.getDescricao() : "-");
        });
        colunaUnidade.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUnidadeMedida()));
        colunaValor.setCellValueFactory(c -> {
            Double valor = c.getValue().getValorUnitarioPadrao();
            return new SimpleStringProperty(FORMATO_BRL.format(valor != null ? valor : 0.0));
        });
        colunaEstoque.setCellValueFactory(c -> {
            CatalogoItem item = c.getValue();
            if (item.getTipo() == TipoCatalogoItem.SERVICO) {
                return new SimpleStringProperty("-");
            }
            return new SimpleStringProperty(String.valueOf(item.getEstoqueAtual() != null ? item.getEstoqueAtual() : 0));
        });

        tabelaCatalogo.setItems(itensTabela);
        tabelaCatalogo.getSelectionModel().selectedItemProperty().addListener(
                (obs, anterior, atual) -> preencherFormulario(atual));

        List<TipoCatalogoItem> opcoesFiltro = new ArrayList<>();
        opcoesFiltro.add(null);
        opcoesFiltro.addAll(List.of(TipoCatalogoItem.values()));
        comboFiltroTipo.setItems(FXCollections.observableArrayList(opcoesFiltro));
        comboFiltroTipo.setConverter(new StringConverter<>() {
            @Override
            public String toString(TipoCatalogoItem tipo) {
                return tipo == null ? "Todos os tipos" : tipo.getDescricao();
            }

            @Override
            public TipoCatalogoItem fromString(String s) {
                return null;
            }
        });
        comboFiltroTipo.valueProperty().addListener((obs, ant, atual) -> recarregarTabela());
        campoBusca.textProperty().addListener((obs, ant, atual) -> recarregarTabela());

        comboTipo.setItems(FXCollections.observableArrayList(TipoCatalogoItem.values()));
        comboTipo.setConverter(new StringConverter<>() {
            @Override
            public String toString(TipoCatalogoItem tipo) {
                return tipo == null ? "" : tipo.getDescricao();
            }

            @Override
            public TipoCatalogoItem fromString(String s) {
                return null;
            }
        });
        comboTipo.valueProperty().addListener((obs, ant, atual) -> {
            if (atual == TipoCatalogoItem.SERVICO) {
                if (campoUnidadeMedida.getText() == null || campoUnidadeMedida.getText().isBlank()
                        || "UN".equalsIgnoreCase(campoUnidadeMedida.getText().trim())) {
                    campoUnidadeMedida.setText("HR");
                }
                campoEstoqueAtual.setText("0");
            } else if (atual == TipoCatalogoItem.PECA && (campoUnidadeMedida.getText() == null
                    || campoUnidadeMedida.getText().isBlank())) {
                campoUnidadeMedida.setText("UN");
            }
        });

        btnExcluir.setDisable(true);
    }

    /**
     * Injeta o servico de catalogo e o callback de atualizacao do contador do outbox.
     *
     * @param catalogoService servico transacional do catalogo
     * @param aoAlterarDados  callback disparado apos gravacoes no outbox
     */
    public void configurar(CatalogoDesktopService catalogoService, Runnable aoAlterarDados) {
        this.catalogoService = catalogoService;
        this.aoAlterarDados = aoAlterarDados;
        recarregarTabela();
        novoItem();
    }

    /**
     * Limpa o formulario para cadastrar uma nova peca ou servico.
     */
    @FXML
    public void novoItem() {
        itemSelecionado = null;
        tabelaCatalogo.getSelectionModel().clearSelection();
        campoCodigo.clear();
        campoNome.clear();
        comboTipo.setValue(TipoCatalogoItem.PECA);
        campoUnidadeMedida.setText("UN");
        campoValorUnitario.setText("0.00");
        campoEstoqueAtual.setText("0");
        btnExcluir.setDisable(true);
        limparFeedback();
    }

    /**
     * Salva um novo item ou atualiza o item selecionado, registrando evento no outbox.
     */
    @FXML
    public void salvarItem() {
        try {
            Double valor = interpretarDecimal(campoValorUnitario.getText(), "valor unitario padrao");
            Integer estoque = interpretarInteiro(campoEstoqueAtual.getText());

            if (itemSelecionado == null) {
                CatalogoItem novo = new CatalogoItem(
                        campoCodigo.getText(),
                        campoNome.getText(),
                        comboTipo.getValue(),
                        campoUnidadeMedida.getText(),
                        valor,
                        estoque);
                CatalogoItem salvo = catalogoService.cadastrar(novo);
                recarregarTabela();
                notificarAlteracao();
                selecionarNaTabela(salvo.getId());
                exibirSucesso("Item " + salvo.getCodigo() + " cadastrado e enfileirado no outbox.");
            } else {
                itemSelecionado.setCodigo(campoCodigo.getText());
                itemSelecionado.setNome(campoNome.getText());
                itemSelecionado.setTipo(comboTipo.getValue());
                itemSelecionado.setUnidadeMedida(campoUnidadeMedida.getText());
                itemSelecionado.setValorUnitarioPadrao(valor);
                itemSelecionado.setEstoqueAtual(estoque);
                CatalogoItem atualizado = catalogoService.atualizar(itemSelecionado);
                recarregarTabela();
                notificarAlteracao();
                selecionarNaTabela(atualizado.getId());
                exibirSucesso("Item " + atualizado.getCodigo() + " atualizado e enfileirado no outbox.");
            }
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    /**
     * Remove o item selecionado do catalogo local e registra a exclusao no outbox.
     */
    @FXML
    public void excluirItem() {
        if (itemSelecionado == null || itemSelecionado.getId() == null) {
            exibirErro("Selecione um item de catalogo para excluir.");
            return;
        }
        try {
            String codigo = itemSelecionado.getCodigo();
            catalogoService.remover(itemSelecionado.getId());
            recarregarTabela();
            notificarAlteracao();
            novoItem();
            exibirSucesso("Item " + codigo + " removido do catalogo.");
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    private void recarregarTabela() {
        if (catalogoService == null) {
            return;
        }
        itensTabela.setAll(catalogoService.listar(comboFiltroTipo.getValue(), campoBusca.getText()));
    }

    private void preencherFormulario(CatalogoItem item) {
        itemSelecionado = item;
        if (item == null) {
            btnExcluir.setDisable(true);
            return;
        }
        campoCodigo.setText(item.getCodigo());
        campoNome.setText(item.getNome());
        comboTipo.setValue(item.getTipo());
        campoUnidadeMedida.setText(item.getUnidadeMedida());
        double valor = item.getValorUnitarioPadrao() != null ? item.getValorUnitarioPadrao() : 0.0;
        campoValorUnitario.setText(String.format(Locale.ROOT, "%.2f", valor));
        campoEstoqueAtual.setText(String.valueOf(item.getEstoqueAtual() != null ? item.getEstoqueAtual() : 0));
        btnExcluir.setDisable(false);
        limparFeedback();
    }

    private void selecionarNaTabela(Integer id) {
        if (id == null) {
            return;
        }
        for (CatalogoItem item : itensTabela) {
            if (id.equals(item.getId())) {
                tabelaCatalogo.getSelectionModel().select(item);
                return;
            }
        }
    }

    private Double interpretarDecimal(String texto, String nomeCampo) {
        if (texto == null || texto.isBlank()) {
            return 0.0;
        }
        String normalizado = texto.trim().replace("R$", "").replace(" ", "").replace(",", ".");
        try {
            return Double.parseDouble(normalizado);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Informe um " + nomeCampo + " numerico valido (ex.: 149.90).");
        }
    }

    private Integer interpretarInteiro(String texto) {
        if (texto == null || texto.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Informe um estoque atual inteiro valido.");
        }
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
