package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.EventoOutbox;
import br.ufg.inf.ordemsync.orm.LaudoTecnico;
import br.ufg.inf.ordemsync.orm.LaudoTecnicoRepositorio;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.OrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.PrioridadeOS;
import br.ufg.inf.ordemsync.orm.StatusEnvioOutbox;
import br.ufg.inf.ordemsync.orm.StatusOrdemServico;
import br.ufg.inf.ordemsync.orm.Tecnico;
import br.ufg.inf.ordemsync.orm.TecnicoRepositorio;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do OrdemServicoDesktopService (gravacao atomica de OS, Laudo 1:1 e EventoOutbox)")
class OrdemServicoDesktopServiceTest {

    private Database database;
    private OrdemServicoDesktopService servico;
    private OutboxRepositorio outboxRepositorio;
    private Cliente cliente;
    private Ativo ativo;
    private Tecnico tecnico;

    @BeforeEach
    void configurarAmbiente() {
        database = Database.abrirEmMemoria();
        ClienteRepositorio clienteRepo = new ClienteRepositorio(database.getConnectionSource());
        AtivoRepositorio ativoRepo = new AtivoRepositorio(database.getConnectionSource());
        TecnicoRepositorio tecnicoRepo = new TecnicoRepositorio(database.getConnectionSource());
        OrdemServicoRepositorio ordemRepo = new OrdemServicoRepositorio(database.getConnectionSource());
        LaudoTecnicoRepositorio laudoRepo = new LaudoTecnicoRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());

        servico = new OrdemServicoDesktopService(
                database, ordemRepo, laudoRepo, clienteRepo, ativoRepo, tecnicoRepo, outboxRepositorio);

        cliente = clienteRepo.criar(new Cliente(
                "Juliana Alves", "222.333.444-55", "(62) 98888-1111", "juliana@exemplo.com", "Setor Bueno"));
        ativo = ativoRepo.criar(new Ativo(
                cliente, CategoriaAtivo.VEICULO, "ABC1D23", "Toyota", "Corolla XEi", "Sedan"));
        tecnico = tecnicoRepo.criar(new Tecnico(
                "Rafael Costa", "Mecanica Eletronica", "CREA-GO-9876", true));
    }

    @AfterEach
    void limparAmbiente() {
        database.close();
    }

    @Test
    @DisplayName("Deve abrir OS e gravar EventoOutbox PENDENTE de forma atomica na mesma transacao")
    void deveAbrirOrdemEGravarOutboxAtomicamente() {
        OrdemServico nova = new OrdemServico(
                cliente, ativo, tecnico, PrioridadeOS.ALTA,
                "Falha na injecao eletronica", "Luz da injecao acesa no painel", "", 450.0);

        OrdemServico salva = servico.abrirOrdem(nova);

        assertNotNull(salva.getId());
        assertNotNull(salva.getProtocolo());
        assertEquals(StatusOrdemServico.ABERTA, salva.getStatus());

        List<EventoOutbox> eventos = outboxRepositorio.listarPorEntidadeEId(
                OrdemServicoDesktopService.ENTIDADE_ORDEM_SERVICO, salva.getId());
        assertEquals(1, eventos.size());
        assertEquals(OperacaoOutbox.CRIACAO, eventos.get(0).getOperacao());
        assertEquals(StatusEnvioOutbox.PENDENTE, eventos.get(0).getStatusEnvio());
        assertTrue(eventos.get(0).getPayloadJson().contains(salva.getProtocolo()));
    }

    @Test
    @DisplayName("Deve emitir e atualizar LaudoTecnico 1:1 incluindo o laudo no payload de EventoOutbox")
    void deveEmitirEAtualizarLaudo1Para1ComEventoOutbox() {
        OrdemServico salva = servico.abrirOrdem(new OrdemServico(
                cliente, ativo, tecnico, PrioridadeOS.NORMAL,
                "Revisao de freios", "Ruido ao frear", "", 320.0));

        LaudoTecnico criado = servico.salvarLaudoTecnico(
                salva.getId(),
                "Pastilhas dianteiras abaixo da espessura minima",
                "Desgaste natural por quilometragem",
                "Substituicao do jogo de pastilhas e sangria do fluido",
                90,
                "Revisar em 10.000 km");
        assertNotNull(criado.getId());

        LaudoTecnico atualizado = servico.salvarLaudoTecnico(
                salva.getId(),
                "Pastilhas dianteiras e discos desgastados",
                "Desgaste natural por quilometragem",
                "Substituicao de pastilhas, retifica de discos e sangria",
                120,
                "Revisar em 10.000 km");
        assertEquals(criado.getId(), atualizado.getId());
        assertEquals(120, atualizado.getGarantiaDias());

        List<EventoOutbox> eventos = outboxRepositorio.listarPorEntidadeEId(
                OrdemServicoDesktopService.ENTIDADE_ORDEM_SERVICO, salva.getId());
        assertEquals(3, eventos.size());
        assertTrue(eventos.get(2).getPayloadJson().contains("laudoTecnico"));
        assertTrue(eventos.get(2).getPayloadJson().contains("retifica de discos"));
    }

    @Test
    @DisplayName("Deve validar maquina de estados ao atualizar status via servico desktop")
    void deveValidarMaquinaDeEstadosAoAtualizar() {
        OrdemServico salva = servico.abrirOrdem(new OrdemServico(
                cliente, ativo, tecnico, PrioridadeOS.NORMAL,
                "Troca de bateria", "Bateria descarregando", "", 290.0));

        assertThrows(IllegalStateException.class,
                () -> servico.transicionarStatus(salva.getId(), StatusOrdemServico.CONCLUIDA));

        OrdemServico emDiag = servico.transicionarStatus(salva.getId(), StatusOrdemServico.EM_DIAGNOSTICO);
        assertEquals(StatusOrdemServico.EM_DIAGNOSTICO, emDiag.getStatus());
    }
}
