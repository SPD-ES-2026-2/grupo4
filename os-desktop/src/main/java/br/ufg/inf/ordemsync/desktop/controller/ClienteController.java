package br.ufg.inf.ordemsync.desktop.controller;

import br.ufg.inf.ordemsync.desktop.servico.ClienteDesktopService;
import br.ufg.inf.ordemsync.orm.Cliente;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

/**
 * Controlador JavaFX da tela de cadastro, consulta, edicao e exclusao de clientes.
 * Mantem a camada de apresentacao leve delegando regras de negocio para {@link ClienteDesktopService}.
 */
public class ClienteController {

    @FXML
    private TextField campoBusca;

    @FXML
    private TableView<Cliente> tabelaClientes;

    @FXML
    private TableColumn<Cliente, Integer> colunaId;

    @FXML
    private TableColumn<Cliente, String> colunaNome;

    @FXML
    private TableColumn<Cliente, String> colunaDocumento;

    @FXML
    private TableColumn<Cliente, String> colunaTelefone;

    @FXML
    private TableColumn<Cliente, String> colunaEmail;

    @FXML
    private TextField campoNome;

    @FXML
    private TextField campoDocumento;

    @FXML
    private TextField campoTelefone;

    @FXML
    private TextField campoEmail;

    @FXML
    private TextField campoEndereco;

    @FXML
    private Button btnExcluir;

    @FXML
    private Label rotuloFeedback;

    private final ObservableList<Cliente> itensTabela = FXCollections.observableArrayList();
    private ClienteDesktopService clienteService;
    private Runnable aoAlterarDados;
    private Cliente clienteSelecionado;

    /**
     * Construtor padrao instanciado pelo {@code FXMLLoader}.
     */
    public ClienteController() {
    }

    /**
     * Inicializa as colunas da tabela e ouvintes de selecao/busca apos o carregamento do FXML.
     */
    @FXML
    public void initialize() {
        colunaId.setCellValueFactory(celula -> new SimpleObjectProperty<>(celula.getValue().getId()));
        colunaNome.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getNome()));
        colunaDocumento.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getDocumento()));
        colunaTelefone.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getTelefone()));
        colunaEmail.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getEmail()));

        tabelaClientes.setItems(itensTabela);
        tabelaClientes.getSelectionModel().selectedItemProperty().addListener(
                (obs, anterior, atual) -> preencherFormulario(atual));

        campoBusca.textProperty().addListener((obs, anterior, atual) -> recarregarTabela());
        btnExcluir.setDisable(true);
    }

    /**
     * Injeta o servico de clientes e o callback de notificacao de alteracoes no outbox.
     *
     * @param clienteService servico de regras de negocio de clientes
     * @param aoAlterarDados acao executada apos inclusao, alteracao ou exclusao
     */
    public void configurar(ClienteDesktopService clienteService, Runnable aoAlterarDados) {
        this.clienteService = clienteService;
        this.aoAlterarDados = aoAlterarDados;
        recarregarTabela();
    }

    /**
     * Limpa o formulario para iniciar o cadastro de um novo cliente.
     */
    @FXML
    public void novoCliente() {
        clienteSelecionado = null;
        tabelaClientes.getSelectionModel().clearSelection();
        campoNome.clear();
        campoDocumento.clear();
        campoTelefone.clear();
        campoEmail.clear();
        campoEndereco.clear();
        btnExcluir.setDisable(true);
        limparFeedback();
        campoNome.requestFocus();
    }

    /**
     * Salva um novo cliente ou atualiza o cliente selecionado, registrando o evento no outbox.
     */
    @FXML
    public void salvarCliente() {
        try {
            if (clienteSelecionado == null) {
                Cliente novo = new Cliente(
                        campoNome.getText(),
                        campoDocumento.getText(),
                        campoTelefone.getText(),
                        campoEmail.getText(),
                        campoEndereco.getText());
                clienteService.cadastrar(novo);
                exibirSucesso("Cliente cadastrado localmente e enfileirado no outbox.");
            } else {
                clienteSelecionado.setNome(campoNome.getText());
                clienteSelecionado.setDocumento(campoDocumento.getText());
                clienteSelecionado.setTelefone(campoTelefone.getText());
                clienteSelecionado.setEmail(campoEmail.getText());
                clienteSelecionado.setEndereco(campoEndereco.getText());
                clienteService.atualizar(clienteSelecionado);
                exibirSucesso("Cliente atualizado localmente e evento gravado no outbox.");
            }

            recarregarTabela();
            notificarAlteracao();
            novoCliente();
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    /**
     * Remove o cliente selecionado no SQLite e registra a exclusao no outbox.
     */
    @FXML
    public void excluirCliente() {
        if (clienteSelecionado == null || clienteSelecionado.getId() == null) {
            exibirErro("Selecione um cliente na tabela antes de excluir.");
            return;
        }
        try {
            clienteService.remover(clienteSelecionado.getId());
            recarregarTabela();
            notificarAlteracao();
            novoCliente();
            exibirSucesso("Cliente removido e exclusao registrada no outbox.");
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    private void recarregarTabela() {
        if (clienteService == null) {
            return;
        }
        List<Cliente> clientes = clienteService.listar(campoBusca.getText());
        itensTabela.setAll(clientes);
    }

    private void preencherFormulario(Cliente cliente) {
        clienteSelecionado = cliente;
        if (cliente == null) {
            btnExcluir.setDisable(true);
            return;
        }
        campoNome.setText(cliente.getNome());
        campoDocumento.setText(cliente.getDocumento());
        campoTelefone.setText(cliente.getTelefone());
        campoEmail.setText(cliente.getEmail());
        campoEndereco.setText(cliente.getEndereco());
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
