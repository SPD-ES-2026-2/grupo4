package br.ufg.inf.ordemsync.desktop.controller;

import br.ufg.inf.ordemsync.desktop.servico.AtivoDesktopService;
import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
import br.ufg.inf.ordemsync.orm.Cliente;
import javafx.beans.property.SimpleObjectProperty;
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

import java.util.List;

/**
 * Controlador JavaFX da tela de cadastro, consulta, edicao e exclusao de ativos vinculados
 * em relacionamento 1:N a clientes.
 */
public class AtivoController {

    @FXML
    private TextField campoBusca;

    @FXML
    private TableView<Ativo> tabelaAtivos;

    @FXML
    private TableColumn<Ativo, Integer> colunaId;

    @FXML
    private TableColumn<Ativo, String> colunaCliente;

    @FXML
    private TableColumn<Ativo, String> colunaCategoria;

    @FXML
    private TableColumn<Ativo, String> colunaIdentificador;

    @FXML
    private TableColumn<Ativo, String> colunaMarcaModelo;

    @FXML
    private ComboBox<Cliente> comboCliente;

    @FXML
    private ComboBox<CategoriaAtivo> comboCategoria;

    @FXML
    private TextField campoIdentificadorUnico;

    @FXML
    private TextField campoMarca;

    @FXML
    private TextField campoModelo;

    @FXML
    private TextField campoDescricaoResumida;

    @FXML
    private Button btnExcluir;

    @FXML
    private Label rotuloFeedback;

    private final ObservableList<Ativo> itensTabela = FXCollections.observableArrayList();
    private final ObservableList<Cliente> clientesDisponiveis = FXCollections.observableArrayList();
    private AtivoDesktopService ativoService;
    private Runnable aoAlterarDados;
    private Ativo ativoSelecionado;

    /**
     * Construtor padrao instanciado pelo {@code FXMLLoader}.
     */
    public AtivoController() {
    }

    /**
     * Inicializa colunas da tabela, conversores dos seletores e ouvintes apos carregar o FXML.
     */
    @FXML
    public void initialize() {
        colunaId.setCellValueFactory(celula -> new SimpleObjectProperty<>(celula.getValue().getId()));
        colunaCliente.setCellValueFactory(celula -> {
            Cliente cliente = celula.getValue().getCliente();
            String nome = cliente != null ? cliente.getNome() : "-";
            return new SimpleStringProperty(nome);
        });
        colunaCategoria.setCellValueFactory(celula -> {
            CategoriaAtivo categoria = celula.getValue().getCategoria();
            String texto = categoria != null ? categoria.getDescricao() : "-";
            return new SimpleStringProperty(texto);
        });
        colunaIdentificador.setCellValueFactory(
                celula -> new SimpleStringProperty(celula.getValue().getIdentificadorUnico()));
        colunaMarcaModelo.setCellValueFactory(
                celula -> new SimpleStringProperty(
                        celula.getValue().getMarca() + " " + celula.getValue().getModelo()));

        tabelaAtivos.setItems(itensTabela);
        tabelaAtivos.getSelectionModel().selectedItemProperty().addListener(
                (obs, anterior, atual) -> preencherFormulario(atual));

        comboCliente.setItems(clientesDisponiveis);
        comboCliente.setConverter(new StringConverter<>() {
            @Override
            public String toString(Cliente cliente) {
                if (cliente == null) {
                    return "";
                }
                return cliente.getNome() + " (" + cliente.getDocumento() + ")";
            }

            @Override
            public Cliente fromString(String string) {
                return null;
            }
        });

        comboCategoria.setItems(FXCollections.observableArrayList(CategoriaAtivo.values()));
        comboCategoria.setConverter(new StringConverter<>() {
            @Override
            public String toString(CategoriaAtivo categoria) {
                return categoria == null ? "" : categoria.getDescricao();
            }

            @Override
            public CategoriaAtivo fromString(String string) {
                return null;
            }
        });

        campoBusca.textProperty().addListener((obs, anterior, atual) -> recarregarTabela());
        btnExcluir.setDisable(true);
    }

    /**
     * Injeta o servico de ativos e o callback de atualizacao do contador de eventos outbox.
     *
     * @param ativoService   servico de regras de negocio de ativos
     * @param aoAlterarDados acao executada apos inclusao, alteracao ou exclusao
     */
    public void configurar(AtivoDesktopService ativoService, Runnable aoAlterarDados) {
        this.ativoService = ativoService;
        this.aoAlterarDados = aoAlterarDados;
        recarregarClientes();
        recarregarTabela();
    }

    /**
     * Limpa o formulario para iniciar o cadastro de um novo ativo.
     */
    @FXML
    public void novoAtivo() {
        ativoSelecionado = null;
        tabelaAtivos.getSelectionModel().clearSelection();
        comboCliente.getSelectionModel().clearSelection();
        comboCategoria.getSelectionModel().clearSelection();
        campoIdentificadorUnico.clear();
        campoMarca.clear();
        campoModelo.clear();
        campoDescricaoResumida.clear();
        btnExcluir.setDisable(true);
        limparFeedback();
        campoIdentificadorUnico.requestFocus();
    }

    /**
     * Salva um novo ativo ou atualiza o ativo selecionado, gravando evento no outbox.
     */
    @FXML
    public void salvarAtivo() {
        try {
            if (ativoSelecionado == null) {
                Ativo novo = new Ativo(
                        comboCliente.getValue(),
                        comboCategoria.getValue(),
                        campoIdentificadorUnico.getText(),
                        campoMarca.getText(),
                        campoModelo.getText(),
                        campoDescricaoResumida.getText());
                ativoService.cadastrar(novo);
                exibirSucesso("Ativo cadastrado localmente e enfileirado no outbox.");
            } else {
                ativoSelecionado.setCliente(comboCliente.getValue());
                ativoSelecionado.setCategoria(comboCategoria.getValue());
                ativoSelecionado.setIdentificadorUnico(campoIdentificadorUnico.getText());
                ativoSelecionado.setMarca(campoMarca.getText());
                ativoSelecionado.setModelo(campoModelo.getText());
                ativoSelecionado.setDescricaoResumida(campoDescricaoResumida.getText());
                ativoService.atualizar(ativoSelecionado);
                exibirSucesso("Ativo atualizado localmente e evento gravado no outbox.");
            }

            recarregarTabela();
            notificarAlteracao();
            novoAtivo();
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    /**
     * Remove o ativo selecionado do SQLite e registra a exclusao no outbox.
     */
    @FXML
    public void excluirAtivo() {
        if (ativoSelecionado == null || ativoSelecionado.getId() == null) {
            exibirErro("Selecione um ativo na tabela antes de excluir.");
            return;
        }
        try {
            ativoService.remover(ativoSelecionado.getId());
            recarregarTabela();
            notificarAlteracao();
            novoAtivo();
            exibirSucesso("Ativo removido e exclusao registrada no outbox.");
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    private void recarregarClientes() {
        if (ativoService == null) {
            return;
        }
        clientesDisponiveis.setAll(ativoService.listarClientesDisponiveis());
    }

    private void recarregarTabela() {
        if (ativoService == null) {
            return;
        }
        List<Ativo> ativos = ativoService.listar(campoBusca.getText());
        itensTabela.setAll(ativos);
    }

    private void preencherFormulario(Ativo ativo) {
        ativoSelecionado = ativo;
        if (ativo == null) {
            btnExcluir.setDisable(true);
            return;
        }
        selecionarClientePorId(ativo.getCliente());
        comboCategoria.setValue(ativo.getCategoria());
        campoIdentificadorUnico.setText(ativo.getIdentificadorUnico());
        campoMarca.setText(ativo.getMarca());
        campoModelo.setText(ativo.getModelo());
        campoDescricaoResumida.setText(ativo.getDescricaoResumida());
        btnExcluir.setDisable(false);
        limparFeedback();
    }

    private void selecionarClientePorId(Cliente clienteAlvo) {
        if (clienteAlvo == null || clienteAlvo.getId() == null) {
            comboCliente.getSelectionModel().clearSelection();
            return;
        }
        for (Cliente item : clientesDisponiveis) {
            if (clienteAlvo.getId().equals(item.getId())) {
                comboCliente.setValue(item);
                return;
            }
        }
        comboCliente.setValue(clienteAlvo);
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
