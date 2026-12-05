package br.ufg.inf.ordemsync.orm;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Year;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes de persistencia SQLite de OrdemServico (1:N) e LaudoTecnico (1:1 unico)")
class OrdemServicoLaudoRepositorioTest {

    private Database database;
    private ClienteRepositorio clienteRepositorio;
    private AtivoRepositorio ativoRepositorio;
    private TecnicoRepositorio tecnicoRepositorio;
    private OrdemServicoRepositorio ordemRepositorio;
    private LaudoTecnicoRepositorio laudoRepositorio;

    private Cliente cliente;
    private Ativo ativo;
    private Tecnico tecnico;

    @BeforeEach
    void configurarBancoEmMemoria() {
        database = Database.abrirEmMemoria();
        clienteRepositorio = new ClienteRepositorio(database.getConnectionSource());
        ativoRepositorio = new AtivoRepositorio(database.getConnectionSource());
        tecnicoRepositorio = new TecnicoRepositorio(database.getConnectionSource());
        ordemRepositorio = new OrdemServicoRepositorio(database.getConnectionSource());
        laudoRepositorio = new LaudoTecnicoRepositorio(database.getConnectionSource());

        cliente = clienteRepositorio.criar(new Cliente(
                "Carlos Mendes", "111.222.333-44", "(62) 99999-0001", "carlos@exemplo.com", "Goiania"));
        ativo = ativoRepositorio.criar(new Ativo(
                cliente, CategoriaAtivo.ELETRONICO, "SN-DELL-5440", "Dell", "Latitude 5440", "Notebook"));
        tecnico = tecnicoRepositorio.criar(new Tecnico(
                "Fernanda Lima", "Eletronica", "CFT-GO-2026", true));
    }

    @AfterEach
    void encerrarBanco() {
        database.close();
    }

    @Test
    @DisplayName("Deve gerar protocolos sequenciais unicos OS-AAAA-NNNN e manter relacoes 1:N com Cliente, Ativo e Tecnico")
    void deveGerarProtocoloSequencialEPersistirRelacionamentos1N() {
        int anoAtual = Year.now().getValue();
        OrdemServico os1 = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, tecnico, PrioridadeOS.ALTA,
                "Notebook nao liga", "Sem sinal no conector de carga", "Entregue com fonte", 350.0));
        OrdemServico os2 = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, null, PrioridadeOS.NORMAL,
                "Limpeza preventiva", "Superaquecimento em carga", "", 180.0));

        assertNotNull(os1.getId());
        assertEquals("OS-" + anoAtual + "-0001", os1.getProtocolo());
        assertEquals("OS-" + anoAtual + "-0002", os2.getProtocolo());

        Optional<OrdemServico> buscada = ordemRepositorio.buscarPorProtocolo(os1.getProtocolo());
        assertTrue(buscada.isPresent());
        assertEquals(cliente.getId(), buscada.get().getCliente().getId());
        assertEquals(ativo.getId(), buscada.get().getAtivo().getId());
        assertEquals(tecnico.getId(), buscada.get().getTecnico().getId());

        assertEquals(2, ordemRepositorio.buscarPorClienteId(cliente.getId()).size());
        assertEquals(2, ordemRepositorio.buscarPorAtivoId(ativo.getId()).size());
        assertEquals(1, ordemRepositorio.buscarPorTecnicoId(tecnico.getId()).size());
    }

    @Test
    @DisplayName("Deve filtrar ordens por status e trecho de protocolo ou titulo")
    void deveFiltrarPorStatusEProtocolo() {
        OrdemServico os1 = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, tecnico, PrioridadeOS.URGENTE,
                "Troca de SSD NVMe", "Disco com setores defeituosos", "", 600.0));
        OrdemServico os2 = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, tecnico, PrioridadeOS.BAIXA,
                "Atualizacao de BIOS", "Solicitacao preventiva", "", 100.0));

        os1.transicionarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        ordemRepositorio.atualizar(os1);

        List<OrdemServico> emDiagnostico = ordemRepositorio.buscarPorFiltro(StatusOrdemServico.EM_DIAGNOSTICO, null);
        assertEquals(1, emDiagnostico.size());
        assertEquals(os1.getProtocolo(), emDiagnostico.get(0).getProtocolo());

        List<OrdemServico> porProtocolo = ordemRepositorio.buscarPorFiltro(null, os2.getProtocolo());
        assertEquals(1, porProtocolo.size());
        assertEquals(os2.getId(), porProtocolo.get(0).getId());
    }

    @Test
    @DisplayName("Deve persistir LaudoTecnico 1:1 e impedir segundo laudo duplicado para a mesma OrdemServico")
    void deveGarantirUnicidade1Para1DoLaudoTecnico() {
        OrdemServico os = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, tecnico, PrioridadeOS.ALTA,
                "Curto na placa principal", "Equipamento desliga apos 5 segundos", "", 520.0));

        LaudoTecnico laudo = laudoRepositorio.criar(new LaudoTecnico(
                os,
                "Curto-circuito no capacitor ceramico da linha de 19V",
                "Sobretensao na fonte de alimentacao",
                "Substituicao do capacitor SMD e testes de estresse por 4h",
                90,
                "Recomendado uso de filtro de linha"));

        assertNotNull(laudo.getId());
        assertTrue(laudoRepositorio.existeParaOrdemServico(os.getId()));

        Optional<LaudoTecnico> recuperado = laudoRepositorio.buscarPorOrdemServicoId(os.getId());
        assertTrue(recuperado.isPresent());
        assertEquals(90, recuperado.get().getGarantiaDias());
        assertEquals(os.getProtocolo(), recuperado.get().getOrdemServico().getProtocolo());

        LaudoTecnico laudoDuplicado = new LaudoTecnico(
                os, "Outro diagnostico", "Outra causa", "Outra solucao", 30, "");
        assertThrows(PersistenciaException.class, () -> laudoRepositorio.criar(laudoDuplicado));
    }
}
