package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.desktop.servico.DashboardDesktopService.ResumoDashboard;
import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.OrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.PrioridadeOS;
import br.ufg.inf.ordemsync.orm.StatusOrdemServico;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do DashboardDesktopService (contadores por status, OS urgentes e decisoes Web)")
class DashboardDesktopServiceTest {

    private Database database;
    private OrdemServicoRepositorio ordemRepositorio;
    private OutboxRepositorio outboxRepositorio;
    private Cliente cliente;
    private Ativo ativo;

    @BeforeEach
    void configurarBanco() {
        database = Database.abrirEmMemoria();
        ClienteRepositorio clienteRepo = new ClienteRepositorio(database.getConnectionSource());
        AtivoRepositorio ativoRepo = new AtivoRepositorio(database.getConnectionSource());
        ordemRepositorio = new OrdemServicoRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());

        cliente = clienteRepo.criar(new Cliente(
                "Fernanda Lima", "333.444.555-66", "(62) 99123-4567", "fernanda@exemplo.com", "Jardim Goias"));
        ativo = ativoRepo.criar(new Ativo(
                cliente, CategoriaAtivo.PREDIAL_CLIMATIZACAO, "AC-9000-01", "LG", "Dual Inverter 18k", "Ar condicionado"));
    }

    @AfterEach
    void encerrarBanco() {
        database.close();
    }

    @Test
    @DisplayName("Deve contabilizar status, priorizar OS urgentes e refletir decisoes vindas da Web no SQLite")
    void deveConsolidarIndicadoresEDecisoesClienteNoDashboard() {
        ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, null, PrioridadeOS.URGENTE,
                "Parada critica de servidor", "Compressor parou na sala tecnica", "", 1500.0));

        OrdemServico osAprovada = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, null, PrioridadeOS.ALTA,
                "Recarga de gas refrigerante", "Baixo rendimento termico", "", 480.0));
        osAprovada.transicionarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        osAprovada.transicionarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        ordemRepositorio.atualizar(osAprovada);
        ordemRepositorio.aplicarDecisaoCliente(osAprovada.getId().longValue(), true, "Aprovado pelo portal web.");

        OrdemServico osConcluida = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, null, PrioridadeOS.URGENTE,
                "Manutencao preventiva", "Limpeza trimestral", "", 220.0));
        osConcluida.transicionarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        osConcluida.transicionarStatus(StatusOrdemServico.EM_EXECUCAO);
        osConcluida.transicionarStatus(StatusOrdemServico.CONCLUIDA);
        ordemRepositorio.atualizar(osConcluida);

        DashboardDesktopService servicoOnline = new DashboardDesktopService(
                ordemRepositorio, outboxRepositorio, () -> true);
        ResumoDashboard resumo = servicoOnline.carregarResumo();

        assertTrue(resumo.online());
        assertEquals(3L, resumo.totalOrdens());
        assertEquals(1L, resumo.contadoresPorStatus().get(StatusOrdemServico.ABERTA));
        assertEquals(1L, resumo.contadoresPorStatus().get(StatusOrdemServico.EM_EXECUCAO));
        assertEquals(1L, resumo.contadoresPorStatus().get(StatusOrdemServico.CONCLUIDA));
        assertEquals(0L, resumo.contadoresPorStatus().get(StatusOrdemServico.CANCELADA));

        assertEquals(2, resumo.ordensUrgentes().size());
        assertEquals(PrioridadeOS.URGENTE, resumo.ordensUrgentes().get(0).getPrioridade());
        assertEquals(PrioridadeOS.ALTA, resumo.ordensUrgentes().get(1).getPrioridade());

        assertEquals(1, resumo.decisoesRecentesWeb().size());
        assertEquals(Boolean.TRUE, resumo.decisoesRecentesWeb().get(0).getAprovadaPeloCliente());
        assertEquals("Aprovado pelo portal web.", resumo.decisoesRecentesWeb().get(0).getComentarioCliente());

        DashboardDesktopService servicoOffline = new DashboardDesktopService(
                ordemRepositorio, outboxRepositorio, () -> false);
        assertFalse(servicoOffline.carregarResumo().online());
    }
}
