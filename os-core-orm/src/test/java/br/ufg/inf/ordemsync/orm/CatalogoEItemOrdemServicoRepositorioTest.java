package br.ufg.inf.ordemsync.orm;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes de relacao N:M entre OrdemServico e CatalogoItem com calculo de subtotais e valorTotal")
class CatalogoEItemOrdemServicoRepositorioTest {

    private Database database;
    private ClienteRepositorio clienteRepositorio;
    private AtivoRepositorio ativoRepositorio;
    private OrdemServicoRepositorio ordemRepositorio;
    private CatalogoItemRepositorio catalogoRepositorio;
    private ItemOrdemServicoRepositorio itemRepositorio;

    private OrdemServico os1;
    private OrdemServico os2;

    @BeforeEach
    void prepararBancoEmMemoria() {
        database = Database.abrirEmMemoria();
        clienteRepositorio = new ClienteRepositorio(database.getConnectionSource());
        ativoRepositorio = new AtivoRepositorio(database.getConnectionSource());
        ordemRepositorio = new OrdemServicoRepositorio(database.getConnectionSource());
        catalogoRepositorio = new CatalogoItemRepositorio(database.getConnectionSource());
        itemRepositorio = new ItemOrdemServicoRepositorio(database.getConnectionSource(), ordemRepositorio);

        Cliente cliente = clienteRepositorio.criar(
                new Cliente("Carlos Eduardo", "111.222.333-44", "(62) 98888-1010", "carlos@ex.com", "Centro"));
        Ativo ativo = ativoRepositorio.criar(
                new Ativo(cliente, CategoriaAtivo.ELETRONICO, "SN-NB-7788", "Lenovo", "ThinkPad", "Notebook"));

        os1 = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, null, PrioridadeOS.ALTA, "Troca de SSD e revisao", "Sistema lento", "", 0.0));
        os2 = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, null, PrioridadeOS.NORMAL, "Manutencao preventiva", "Aquecimento", "", 0.0));
    }

    @AfterEach
    void encerrarBanco() {
        database.close();
    }

    @Test
    @DisplayName("Deve cadastrar pecas e servicos no catalogo, filtrar por tipo/termo e rejeitar codigo duplicado")
    void deveGerenciarCatalogoEValidarCodigoUnico() {
        CatalogoItem peca = catalogoRepositorio.criar(
                new CatalogoItem("PEC-001", "SSD NVMe 1TB", TipoCatalogoItem.PECA, "UN", 380.0, 12));
        CatalogoItem servico = catalogoRepositorio.criar(
                new CatalogoItem("SRV-001", "Instalacao de Sistema", TipoCatalogoItem.SERVICO, "HR", 120.0, 0));

        assertNotNull(peca.getId());
        assertNotNull(servico.getId());
        assertEquals(1, catalogoRepositorio.buscarPorTipo(TipoCatalogoItem.PECA).size());
        assertEquals(1, catalogoRepositorio.buscarPorFiltro(TipoCatalogoItem.SERVICO, "Sistema").size());
        assertTrue(catalogoRepositorio.buscarPorCodigo("PEC-001").isPresent());

        assertThrows(PersistenciaException.class, () -> catalogoRepositorio.criar(
                new CatalogoItem("PEC-001", "Outro SSD", TipoCatalogoItem.PECA, "UN", 200.0, 5)));
    }

    @Test
    @DisplayName("Deve resolver relacao N:M calculando subtotais e recalculando valorTotal da OS automaticamente")
    void deveResolverRelacaoNmERecalcularValorTotalAutomaticamente() {
        CatalogoItem ssd = catalogoRepositorio.criar(
                new CatalogoItem("PEC-SSD", "SSD NVMe 1TB", TipoCatalogoItem.PECA, "UN", 350.0, 8));
        CatalogoItem maoDeObra = catalogoRepositorio.criar(
                new CatalogoItem("SRV-MO", "Hora Tecnica Especializada", TipoCatalogoItem.SERVICO, "HR", 120.0, 0));

        // OS 1: 2x SSD (700 - 50 desc = 650) + 1.5h Mao de Obra (180 - 0 = 180) => Total = 830.00
        ItemOrdemServico item1 = itemRepositorio.criar(new ItemOrdemServico(os1, ssd, 2.0, 350.0, 50.0));
        ItemOrdemServico item2 = itemRepositorio.criar(new ItemOrdemServico(os1, maoDeObra, 1.5, 120.0, 0.0));

        assertEquals(650.0, item1.getSubtotal(), 0.001);
        assertEquals(180.0, item2.getSubtotal(), 0.001);

        OrdemServico os1Recarregada = ordemRepositorio.buscarPorId(os1.getId()).orElseThrow();
        assertEquals(830.0, os1Recarregada.getValorTotal(), 0.001);

        // Relacao N:M — mesmo item de catalogo reutilizado na OS 2
        itemRepositorio.criar(new ItemOrdemServico(os2, maoDeObra, 2.0, 120.0, 20.0));
        assertEquals(2, itemRepositorio.listarPorCatalogoItemId(maoDeObra.getId()).size());
        assertEquals(220.0, ordemRepositorio.buscarPorId(os2.getId()).orElseThrow().getValorTotal(), 0.001);

        // Atualizacao do item 2 na OS 1: 2.5h * 120 - 30 = 270.00 => Novo total OS 1 = 650 + 270 = 920.00
        item2.setQuantidade(2.5);
        item2.setDesconto(30.0);
        itemRepositorio.atualizar(item2);
        assertEquals(270.0, item2.getSubtotal(), 0.001);
        assertEquals(920.0, ordemRepositorio.buscarPorId(os1.getId()).orElseThrow().getValorTotal(), 0.001);

        // Remocao do item 1 da OS 1 => Novo total OS 1 = 270.00
        assertTrue(itemRepositorio.removerPorId(item1.getId()));
        List<ItemOrdemServico> restantes = itemRepositorio.listarPorOrdemServicoId(os1.getId());
        assertEquals(1, restantes.size());
        assertEquals(270.0, ordemRepositorio.buscarPorId(os1.getId()).orElseThrow().getValorTotal(), 0.001);
    }

    @Test
    @DisplayName("Deve impedir quantidade nao positiva e limitar subtotal minimo a zero quando desconto excede bruto")
    void deveValidarParametrosNumericosDeItemOrdemServico() {
        CatalogoItem peca = catalogoRepositorio.criar(
                new CatalogoItem("PEC-009", "Pasta Termica", TipoCatalogoItem.PECA, "UN", 45.0, 20));

        assertThrows(IllegalArgumentException.class,
                () -> new ItemOrdemServico(os1, peca, 0.0, 45.0, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> new ItemOrdemServico(os1, peca, 1.0, -10.0, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> new ItemOrdemServico(os1, peca, 1.0, 45.0, -5.0));

        ItemOrdemServico descontoTotal = new ItemOrdemServico(os1, peca, 1.0, 45.0, 100.0);
        assertEquals(0.0, descontoTotal.getSubtotal(), 0.001);
    }
}
