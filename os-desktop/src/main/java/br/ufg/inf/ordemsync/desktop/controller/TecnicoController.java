package br.ufg.inf.ordemsync.desktop.controller;

import br.ufg.inf.ordemsync.desktop.servico.TecnicoDesktopService;
import br.ufg.inf.ordemsync.orm.Tecnico;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

/**
 * Controlador JavaFX da tela de cadastro, consulta, edicao e exclusao de tecnicos.
 * Delega validacoes e gravacao na fila outbox para {@link TecnicoDesktopService}.
 */
public class TecnicoController {

    @FXML
    private TextField campoBusca;

    @FXML
    private TableView<Tecnico> tabelaTecnicos;

    @FXML
    private TableColumn<Tecnico, Integer> colunaId;

    @FXML
    private TableColumn<Tecnico, String> colunaNome;

    @FXML
    private TableColumn<Tecnico, String> colunaEspecialidade;

    @FXML
    private TableColumn<Tecnico, String> colunaRegistro;

    @FXML
    private TableColumn<Tecnico, String> colunaStatus;

    @FXML
    private TextField campoNome;

    @FXML
    private TextField campoEspecialidade;

    @FXML
    private TextField campoRegistroProfissional;

    @FXML
    private CheckBox checkAtivo;

    @FXML
    private Button btnExcluir;

    @FXML
    private Label rotuloFeedback;

    private final ObservableList<Tecnico> itensTabela = FXCollections.observableArrayList();
    private TecnicoDesktopService tecnicoService;
    private Runnable aoAlterarDados;
    private Tecnico tecnicoSelecionado;

    /**
     * Construtor padrao instanciado pelo {@code FXMLLoader}.
     */
    public TecnicoController() {
    }

    /**
     * Inicializa as colunas da tabela e ouvintes apos o carregamento do FXML.
     */
    @FXML
    public void initialize() {
        colunaId.setCellValueFactory(celula -> new SimpleObjectProperty<>(celula.getValue().getId()));
        colunaNome.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getNome()));
        colunaEspecialidade.setCellValueFactory(
                celula -> new SimpleStringProperty(celula.getValue().getEspecialidade()));
        colunaRegistro.setCellValueFactory(
                celula -> new SimpleStringProperty(celula.getValue().getRegistroProfissional()));
        colunaStatus.setCellValueFactory(
                celula -> new SimpleStringProperty(celula.getValue().isAtivo() ? "Ativo" : "Inativo"));

        tabelaTecnicos.setItems(itensTabela);
        tabelaTecnicos.getSelectionModel().selectedItemProperty().addListener(
                (obs, anterior, atual) -> preencherFormulario(atual));

        campoBusca.textProperty().addListener((obs, anterior, atual) -> recarregarTabela());
        checkAtivo.setSelected(true);
        btnExcluir.setDisable(true);
    }

    /**
     * Injeta o servico de tecnicos e o callback de atualizacao do contador de eventos outbox.
     *
     * @param tecnicoService servico de regras de negocio de tecnicos
     * @param aoAlterarDados acao executada apos inclusao, alteracao ou exclusao
     */
    public void configurar(TecnicoDesktopService tecnicoService, Runnable aoAlterarDados) {
        this.tecnicoService = tecnicoService;
        this.aoAlterarDados = aoAlterarDados;
        recarregarTabela();
    }

    /**
     * Limpa o formulario para cadastrar um novo tecnico.
     */
    @FXML
    public void novoTecnico() {
        tecnicoSelecionado = null;
        tabelaTecnicos.getSelectionModel().clearSelection();
        campoNome.clear();
        campoEspecialidade.clear();
        campoRegistroProfissional.clear();
        checkAtivo.setSelected(true);
        btnExcluir.setDisable(true);
        limparFeedback();
        campoNome.requestFocus();
    }

    /**
     * Salva um novo tecnico ou atualiza o tecnico selecionado, gravando evento no outbox.
     */
    @FXML
    public void salvarTecnico() {
        try {
            if (tecnicoSelecionado == null) {
                Tecnico novo = new Tecnico(
                        campoNome.getText(),
                        campoEspecialidade.getText(),
                        campoRegistroProfissional.getText(),
                        checkAtivo.isSelected());
                tecnicoService.cadastrar(novo);
                exibirSucesso("Tecnico cadastrado localmente e enfileirado no outbox.");
            } else {
                tecnicoSelecionado.setNome(campoNome.getText());
                tecnicoSelecionado.setEspecialidade(campoEspecialidade.getText());
                tecnicoSelecionado.setRegistroProfissional(campoRegistroProfissional.getText());
                tecnicoSelecionado.setAtivo(checkAtivo.isSelected());
                tecnicoService.atualizar(tecnicoSelecionado);
                exibirSucesso("Tecnico atualizado localmente e evento gravado no outbox.");
            }

            recarregarTabela();
            notificarAlteracao();
            novoTecnico();
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    /**
     * Remove o tecnico selecionado do SQLite e registra a exclusao no outbox.
     */
    @FXML
    public void excluirTecnico() {
        if (tecnicoSelecionado == null || tecnicoSelecionado.getId() == null) {
            exibirErro("Selecione um tecnico na tabela antes de excluir.");
            return;
        }
        try {
            tecnicoService.remover(tecnicoSelecionado.getId());
            recarregarTabela();
            notificarAlteracao();
            novoTecnico();
            exibirSucesso("Tecnico removido e exclusao registrada no outbox.");
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    private void recarregarTabela() {
        if (tecnicoService == null) {
            return;
        }
        List<Tecnico> tecnicos = tecnicoService.listar(campoBusca.getText());
        itensTabela.setAll(tecnicos);
    }

    private void preencherFormulario(Tecnico tecnico) {
        tecnicoSelecionado = tecnico;
        if (tecnico == null) {
            btnExcluir.setDisable(true);
            return;
        }
        campoNome.setText(tecnico.getNome());
        campoEspecialidade.setText(tecnico.getEspecialidade());
        campoRegistroProfissional.setText(tecnico.getRegistroProfissional());
        checkAtivo.setSelected(tecnico.isAtivo());
        btnExcluir.setDisable(false);
        limparFeedback();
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
