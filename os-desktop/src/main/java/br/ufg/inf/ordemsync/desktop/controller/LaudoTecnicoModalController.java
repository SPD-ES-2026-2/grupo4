package br.ufg.inf.ordemsync.desktop.controller;

import br.ufg.inf.ordemsync.desktop.servico.OrdemServicoDesktopService;
import br.ufg.inf.ordemsync.orm.LaudoTecnico;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.Optional;

/**
 * Controlador JavaFX do modal de emissao e edicao do {@link LaudoTecnico} 1:1
 * associado a uma {@link OrdemServico}.
 */
public class LaudoTecnicoModalController {

    @FXML
    private Label rotuloCabecalhoOs;

    @FXML
    private TextArea campoDiagnostico;

    @FXML
    private TextArea campoCausaRaiz;

    @FXML
    private TextArea campoSolucao;

    @FXML
    private TextField campoGarantiaDias;

    @FXML
    private TextArea campoObservacoes;

    @FXML
    private Label rotuloFeedback;

    private OrdemServicoDesktopService ordemService;
    private OrdemServico ordemServico;
    private Stage janelaModal;
    private Runnable aoSalvar;

    /**
     * Construtor padrao instanciado pelo {@code FXMLLoader}.
     */
    public LaudoTecnicoModalController() {
    }

    /**
     * Injeta os dados da ordem selecionada, o servico e a janela do modal.
     *
     * @param ordemService servico de ordens de servico e laudos
     * @param ordemServico ordem de servico proprietaria do laudo 1:1
     * @param janelaModal  palco modal que contem esta cena
     * @param aoSalvar     callback executado apos persistir o laudo com sucesso
     */
    public void configurar(
            OrdemServicoDesktopService ordemService,
            OrdemServico ordemServico,
            Stage janelaModal,
            Runnable aoSalvar) {
        this.ordemService = ordemService;
        this.ordemServico = ordemServico;
        this.janelaModal = janelaModal;
        this.aoSalvar = aoSalvar;

        String resumoAtivo = ordemServico.getAtivo() != null
                ? ordemServico.getAtivo().getMarca() + " " + ordemServico.getAtivo().getModelo()
                : "-";
        rotuloCabecalhoOs.setText(ordemServico.getProtocolo() + " — " + ordemServico.getTitulo() + " (" + resumoAtivo + ")");

        Optional<LaudoTecnico> existente = ordemService.buscarLaudoPorOrdemId(ordemServico.getId());
        if (existente.isPresent()) {
            LaudoTecnico laudo = existente.get();
            campoDiagnostico.setText(laudo.getDiagnostico());
            campoCausaRaiz.setText(laudo.getCausaRaiz());
            campoSolucao.setText(laudo.getSolucao());
            campoGarantiaDias.setText(String.valueOf(laudo.getGarantiaDias()));
            campoObservacoes.setText(laudo.getObservacoes());
        } else {
            campoGarantiaDias.setText("90");
        }
    }

    /**
     * Valida e grava o laudo tecnico 1:1 no SQLite com registro atomico no outbox.
     */
    @FXML
    public void salvarLaudo() {
        try {
            String textoGarantia = campoGarantiaDias.getText();
            int garantiaDias = (textoGarantia == null || textoGarantia.isBlank())
                    ? 0
                    : Integer.parseInt(textoGarantia.trim());

            ordemService.salvarLaudoTecnico(
                    ordemServico.getId(),
                    campoDiagnostico.getText(),
                    campoCausaRaiz.getText(),
                    campoSolucao.getText(),
                    garantiaDias,
                    campoObservacoes.getText());

            if (aoSalvar != null) {
                aoSalvar.run();
            }
            fecharModal();
        } catch (NumberFormatException e) {
            exibirErro("Informe um numero inteiro valido para a garantia em dias.");
        } catch (RuntimeException e) {
            exibirErro(e.getMessage());
        }
    }

    /**
     * Fecha o modal sem salvar alteracoes pendentes.
     */
    @FXML
    public void fecharModal() {
        if (janelaModal != null) {
            janelaModal.close();
        }
    }

    private void exibirErro(String mensagem) {
        rotuloFeedback.getStyleClass().removeAll("feedback-erro", "feedback-sucesso");
        rotuloFeedback.getStyleClass().add("feedback-erro");
        rotuloFeedback.setText(mensagem);
    }
}
