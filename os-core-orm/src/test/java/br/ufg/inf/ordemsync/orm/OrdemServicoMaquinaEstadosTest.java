package br.ufg.inf.ordemsync.orm;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes da maquina de estados de OrdemServico e StatusOrdemServico")
class OrdemServicoMaquinaEstadosTest {

    @Test
    @DisplayName("Deve percorrer o fluxo completo valido de ABERTA ate CONCLUIDA preenchendo concluidaEm")
    void devePercorrerFluxoCompletoAteConclusao() {
        OrdemServico os = new OrdemServico();
        assertEquals(StatusOrdemServico.ABERTA, os.getStatus());
        assertNull(os.getConcluidaEm());

        os.transicionarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        assertEquals(StatusOrdemServico.EM_DIAGNOSTICO, os.getStatus());

        os.transicionarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        assertEquals(StatusOrdemServico.AGUARDANDO_APROVACAO, os.getStatus());

        os.transicionarStatus(StatusOrdemServico.EM_EXECUCAO);
        assertEquals(StatusOrdemServico.EM_EXECUCAO, os.getStatus());
        assertNull(os.getConcluidaEm());

        os.transicionarStatus(StatusOrdemServico.CONCLUIDA);
        assertEquals(StatusOrdemServico.CONCLUIDA, os.getStatus());
        assertNotNull(os.getConcluidaEm());
        assertTrue(os.getStatus().isTerminal());
    }

    @Test
    @DisplayName("Deve permitir fluxo direto de EM_DIAGNOSTICO para EM_EXECUCAO e cancelamento de estados ativos")
    void devePermitirAtalhoSemOrcamentoECancelamento() {
        OrdemServico os1 = new OrdemServico();
        os1.transicionarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        os1.transicionarStatus(StatusOrdemServico.EM_EXECUCAO);
        assertEquals(StatusOrdemServico.EM_EXECUCAO, os1.getStatus());

        OrdemServico os2 = new OrdemServico();
        os2.transicionarStatus(StatusOrdemServico.CANCELADA);
        assertEquals(StatusOrdemServico.CANCELADA, os2.getStatus());
        assertTrue(os2.getStatus().isTerminal());
    }

    @Test
    @DisplayName("Deve rejeitar transicoes ilegais como ABERTA -> CONCLUIDA e alteracoes a partir de estados terminais")
    void deveRejeitarTransicoesInvalidas() {
        OrdemServico os = new OrdemServico();
        assertFalse(os.podeTransicionarPara(StatusOrdemServico.CONCLUIDA));
        assertFalse(os.podeTransicionarPara(StatusOrdemServico.EM_EXECUCAO));

        assertThrows(IllegalStateException.class, () -> os.transicionarStatus(StatusOrdemServico.CONCLUIDA));
        assertThrows(IllegalStateException.class, () -> os.transicionarStatus(StatusOrdemServico.EM_EXECUCAO));
        assertThrows(IllegalArgumentException.class, () -> os.transicionarStatus(null));

        os.transicionarStatus(StatusOrdemServico.CANCELADA);
        assertTrue(os.getStatus().obterProximosStatusPermitidos().isEmpty());
        assertThrows(IllegalStateException.class, () -> os.transicionarStatus(StatusOrdemServico.ABERTA));
        assertThrows(IllegalStateException.class, () -> os.transicionarStatus(StatusOrdemServico.EM_DIAGNOSTICO));
    }

    @Test
    @DisplayName("Nao deve permitir reabertura de ordem ja CONCLUIDA")
    void naoDevePermitirTransicaoAposConcluida() {
        OrdemServico os = new OrdemServico();
        os.transicionarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        os.transicionarStatus(StatusOrdemServico.EM_EXECUCAO);
        os.transicionarStatus(StatusOrdemServico.CONCLUIDA);

        assertThrows(IllegalStateException.class, () -> os.transicionarStatus(StatusOrdemServico.CANCELADA));
        assertThrows(IllegalStateException.class, () -> os.transicionarStatus(StatusOrdemServico.EM_EXECUCAO));
    }
}
