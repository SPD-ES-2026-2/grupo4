package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.CatalogoItem;
import br.ufg.inf.ordemsync.orm.CatalogoItemRepositorio;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.ItemOrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.LaudoTecnicoRepositorio;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.OrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.PrioridadeOS;
import br.ufg.inf.ordemsync.orm.Tecnico;
import br.ufg.inf.ordemsync.orm.TecnicoRepositorio;
import br.ufg.inf.ordemsync.orm.TipoCatalogoItem;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do ExportadorOSService (exportacao completa de OS em JSON e XML)")
class ExportadorOSServiceTest {

    private Database database;
    private OrdemServicoDesktopService ordemService;
    private ExportadorOSService exportadorService;
    private OrdemServico ordemCompleta;

    @BeforeEach
    void prepararCenarioCompleto() {
        database = Database.abrirEmMemoria();
        ClienteRepositorio clienteRepo = new ClienteRepositorio(database.getConnectionSource());
        AtivoRepositorio ativoRepo = new AtivoRepositorio(database.getConnectionSource());
        TecnicoRepositorio tecnicoRepo = new TecnicoRepositorio(database.getConnectionSource());
        OrdemServicoRepositorio ordemRepo = new OrdemServicoRepositorio(database.getConnectionSource());
        LaudoTecnicoRepositorio laudoRepo = new LaudoTecnicoRepositorio(database.getConnectionSource());
        CatalogoItemRepositorio catalogoRepo = new CatalogoItemRepositorio(database.getConnectionSource());
        ItemOrdemServicoRepositorio itemRepo = new ItemOrdemServicoRepositorio(database.getConnectionSource(), ordemRepo);
        OutboxRepositorio outboxRepo = new OutboxRepositorio(database.getConnectionSource());

        ordemService = new OrdemServicoDesktopService(
                database, ordemRepo, laudoRepo, clienteRepo, ativoRepo, tecnicoRepo,
                catalogoRepo, itemRepo, outboxRepo);
        exportadorService = new ExportadorOSService(ordemRepo, laudoRepo, itemRepo);

        Cliente cliente = clienteRepo.criar(
                new Cliente("Fernanda Lima", "987.654.321-00", "(62) 99123-4567", "fernanda@ex.com", "Setor Sul"));
        Ativo ativo = ativoRepo.criar(
                new Ativo(cliente, CategoriaAtivo.PREDIAL_CLIMATIZACAO, "AC-LG-18K", "LG", "Dual Inverter 18000", "Split"));
        Tecnico tecnico = tecnicoRepo.criar(
                new Tecnico("Lucas Rocha", "Climatizacao", "CFT-GO-9901", true));

        ordemCompleta = ordemService.abrirOrdem(new OrdemServico(
                cliente, ativo, tecnico, PrioridadeOS.ALTA,
                "Recarga de gas e troca de capacitor", "Aparelho nao gela", "Atendimento urgente", 450.0));

        ordemService.salvarLaudoTecnico(
                ordemCompleta.getId(),
                "Capacitor de partida estufado e pressao baixa",
                "Oscilacao eletrica na rede",
                "Substituido capacitor e realizada carga de gas R410A",
                180,
                "Recomendar protetor de surto");

        CatalogoItem capacitor = catalogoRepo.criar(
                new CatalogoItem("PEC-CAP", "Capacitor 35uF", TipoCatalogoItem.PECA, "UN", 85.0, 10));
        CatalogoItem servico = catalogoRepo.criar(
                new CatalogoItem("SRV-GAS", "Recarga de Gas R410A", TipoCatalogoItem.SERVICO, "UN", 280.0, 0));

        ordemService.adicionarItem(ordemCompleta.getId(), capacitor.getId(), 2.0, 85.0, 10.0); // 160.00
        ordemService.adicionarItem(ordemCompleta.getId(), servico.getId(), 1.0, 280.0, 0.0);   // 280.00
    }

    @AfterEach
    void encerrar() {
        database.close();
    }

    @Test
    @DisplayName("Deve exportar OS completa com cliente, ativo, laudo 1:1 e itens N:M para arquivo JSON valido")
    void deveExportarOrdemCompletaParaJson(@TempDir Path diretorioTemporario) throws Exception {
        Path arquivoJson = diretorioTemporario.resolve("os-exportada.json");
        exportadorService.exportarPorIdParaJson(ordemCompleta.getId(), arquivoJson);

        assertTrue(Files.exists(arquivoJson));
        String conteudo = Files.readString(arquivoJson, StandardCharsets.UTF_8);
        JsonNode raiz = new ObjectMapper().readTree(conteudo);

        assertEquals(ordemCompleta.getProtocolo(), raiz.path("protocolo").asText());
        assertEquals("Fernanda Lima", raiz.path("cliente").path("nome").asText());
        assertEquals("LG", raiz.path("ativo").path("marca").asText());
        assertEquals("Lucas Rocha", raiz.path("tecnico").path("nome").asText());
        assertEquals(180, raiz.path("laudoTecnico").path("garantiaDias").asInt());
        assertEquals(2, raiz.path("itens").size());
        assertEquals(160.0, raiz.path("valorTotalPecas").asDouble(), 0.001);
        assertEquals(280.0, raiz.path("valorTotalServicos").asDouble(), 0.001);
        assertEquals(440.0, raiz.path("valorTotal").asDouble(), 0.001);
    }

    @Test
    @DisplayName("Deve exportar OS completa com cliente, ativo, laudo 1:1 e itens N:M para arquivo XML valido")
    void deveExportarOrdemCompletaParaXml(@TempDir Path diretorioTemporario) throws Exception {
        Path arquivoXml = diretorioTemporario.resolve("os-exportada.xml");
        exportadorService.exportarPorIdParaXml(ordemCompleta.getId(), arquivoXml);

        assertTrue(Files.exists(arquivoXml));
        String conteudo = Files.readString(arquivoXml, StandardCharsets.UTF_8);
        assertTrue(conteudo.startsWith("<?xml"));
        assertTrue(conteudo.contains("<ordemServico>"));
        assertTrue(conteudo.contains("<protocolo>" + ordemCompleta.getProtocolo() + "</protocolo>"));
        assertTrue(conteudo.contains("<itens>"));
        assertTrue(conteudo.contains("<valorTotal>440.0</valorTotal>"));

        XmlMapper xmlMapper = new XmlMapper();
        ExportadorOSService.OrdemServicoExportacao lida = xmlMapper.readValue(
                conteudo, ExportadorOSService.OrdemServicoExportacao.class);
        assertEquals(ordemCompleta.getProtocolo(), lida.getProtocolo());
        assertEquals(2, lida.getItens().size());
        assertEquals(440.0, lida.getValorTotal(), 0.001);
        assertEquals("Fernanda Lima", lida.getCliente().getNome());
    }
}
