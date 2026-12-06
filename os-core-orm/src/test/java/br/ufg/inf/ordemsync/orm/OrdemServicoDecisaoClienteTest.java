package br.ufg.inf.ordemsync.orm;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes da decisao do cliente em OrdemServicoRepositorio")
class OrdemServicoDecisaoClienteTest {

    private Database database;
    private OrdemServicoRepositorio ordemRepositorio;
    private Cliente cliente;
    private Ativo ativo;

    @BeforeEach
    void configurarBanco() {
        database = Database.abrirEmMemoria();
        ClienteRepositorio clienteRepo = new ClienteRepositorio(database.getConnectionSource());
        AtivoRepositorio ativoRepo = new AtivoRepositorio(database.getConnectionSource());
        ordemRepositorio = new OrdemServicoRepositorio(database.getConnectionSource());

        cliente = clienteRepo.criar(new Cliente(
                "Marcos Pereira", "111.222.333-44", "(62) 99900-1234", "marcos@exemplo.com", "Setor Marista"));
        ativo = ativoRepo.criar(new Ativo(
                cliente, CategoriaAtivo.ELETRONICO, "SN-NOTE-99", "Lenovo", "ThinkPad T14", "Notebook"));
    }

    @AfterEach
    void encerrarBanco() {
        database.close();
    }

    @Test
    @DisplayName("Deve aprovar orcamento transitando AGUARDANDO_APROVACAO para EM_EXECUCAO e gravando comentario")
    void deveAprovarOrcamentoETransicionarParaEmExecucao() {
        OrdemServico os = criarOrdemEmAguardandoAprovacao();
        assertNull(os.getAprovadaPeloCliente());

        OrdemServico atualizada = ordemRepositorio.aplicarDecisaoCliente(
                os.getId().longValue(), true, "  Aprovado, pode iniciar o reparo.  ");

        assertEquals(StatusOrdemServico.EM_EXECUCAO, atualizada.getStatus());
        assertEquals(Boolean.TRUE, atualizada.getAprovadaPeloCliente());
        assertEquals("Aprovado, pode iniciar o reparo.", atualizada.getComentarioCliente());
        assertNotNull(atualizada.getDecisaoClienteEm());

        OrdemServico recarregada = ordemRepositorio.buscarPorId(os.getId()).orElseThrow();
        assertEquals(StatusOrdemServico.EM_EXECUCAO, recarregada.getStatus());
        assertTrue(Boolean.TRUE.equals(recarregada.getAprovadaPeloCliente()));
        assertEquals("Aprovado, pode iniciar o reparo.", recarregada.getComentarioCliente());

        List<OrdemServico> comDecisao = ordemRepositorio.listarComDecisaoCliente();
        assertEquals(1, comDecisao.size());
        assertEquals(os.getId(), comDecisao.get(0).getId());
    }

    @Test
    @DisplayName("Deve solicitar revisao transitando AGUARDANDO_APROVACAO para EM_DIAGNOSTICO")
    void deveSolicitarRevisaoETransicionarParaEmDiagnostico() {
        OrdemServico os = criarOrdemEmAguardandoAprovacao();

        OrdemServico atualizada = ordemRepositorio.aplicarDecisaoCliente(
                os.getId().longValue(), false, "Verificar opcao de peca similar com menor custo.");

        assertEquals(StatusOrdemServico.EM_DIAGNOSTICO, atualizada.getStatus());
        assertEquals(Boolean.FALSE, atualizada.getAprovadaPeloCliente());
        assertEquals("Verificar opcao de peca similar com menor custo.", atualizada.getComentarioCliente());
        assertFalse(Boolean.TRUE.equals(atualizada.getAprovadaPeloCliente()));
    }

    @Test
    @DisplayName("Deve rejeitar decisao do cliente quando a ordem nao estiver em AGUARDANDO_APROVACAO")
    void deveRejeitarDecisaoForaDoStatusAguardandoAprovacao() {
        OrdemServico osAberta = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, null, PrioridadeOS.NORMAL,
                "Troca de teclado", "Teclas falhando", "", 220.0));

        assertThrows(IllegalStateException.class,
                () -> ordemRepositorio.aplicarDecisaoCliente(osAberta.getId().longValue(), true, "Ok"));
        assertThrows(IllegalArgumentException.class,
                () -> ordemRepositorio.aplicarDecisaoCliente(null, true, "Ok"));
        assertThrows(IllegalArgumentException.class,
                () -> ordemRepositorio.aplicarDecisaoCliente(99999L, true, "Ok"));
    }

    private OrdemServico criarOrdemEmAguardandoAprovacao() {
        OrdemServico os = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, null, PrioridadeOS.ALTA,
                "Substituicao de placa-mae", "Equipamento nao liga", "", 890.0));
        os.transicionarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        os.transicionarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        return ordemRepositorio.atualizar(os);
    }
}
