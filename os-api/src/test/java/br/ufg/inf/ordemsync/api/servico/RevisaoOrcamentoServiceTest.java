package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.AtualizarItensOSRequisicao;
import br.ufg.inf.ordemsync.api.dto.AtualizarStatusOSRequisicao;
import br.ufg.inf.ordemsync.api.dto.OrdemServicoRequisicao;
import br.ufg.inf.ordemsync.api.dto.OrdemServicoResposta;
import br.ufg.inf.ordemsync.api.modelo.AtivoDocumento;
import br.ufg.inf.ordemsync.api.modelo.ClienteDocumento;
import br.ufg.inf.ordemsync.api.modelo.FichaEletronico;
import br.ufg.inf.ordemsync.api.modelo.ItemOrdemEmbutido;
import br.ufg.inf.ordemsync.api.modelo.MigradorSchemaOS;
import br.ufg.inf.ordemsync.api.modelo.OrdemServicoDocumento;
import br.ufg.inf.ordemsync.api.modelo.PrioridadeOS;
import br.ufg.inf.ordemsync.api.modelo.RevisaoOrcamento;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import br.ufg.inf.ordemsync.api.modelo.TipoCatalogoItem;
import br.ufg.inf.ordemsync.api.repositorio.AtivoMongoRepository;
import br.ufg.inf.ordemsync.api.repositorio.CatalogoItemMongoRepository;
import br.ufg.inf.ordemsync.api.repositorio.ClienteMongoRepository;
import br.ufg.inf.ordemsync.api.repositorio.OrdemServicoMongoRepository;
import br.ufg.inf.ordemsync.api.repositorio.TecnicoMongoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do RevisaoOrcamentoService (Computed Pattern e snapshots imutaveis v1 -> v2 -> v3)")
class RevisaoOrcamentoServiceTest {

    @Mock
    private OrdemServicoMongoRepository ordemRepositorio;

    @Mock
    private ClienteMongoRepository clienteRepositorio;

    @Mock
    private AtivoMongoRepository ativoRepositorio;

    @Mock
    private TecnicoMongoRepository tecnicoRepositorio;

    @Mock
    private CatalogoItemMongoRepository catalogoRepositorio;

    private RevisaoOrcamentoService revisaoService;
    private OrdemServicoService ordemService;

    @BeforeEach
    void configurar() {
        MigradorSchemaOS migrador = new MigradorSchemaOS();
        revisaoService = new RevisaoOrcamentoService(ordemRepositorio, migrador);
        ordemService = new OrdemServicoService(
                ordemRepositorio, clienteRepositorio, ativoRepositorio,
                tecnicoRepositorio, catalogoRepositorio, migrador, revisaoService);
    }

    @Test
    @DisplayName("Deve gerar snapshots imutaveis v1 -> v2 -> v3 automaticamente ao alterar itens e status")
    void deveGerarSnapshotsImutaveisSequenciais() {
        ClienteDocumento cli = new ClienteDocumento("Ana Costa", "123.456.789-00", "(62) 9999-0000", "ana@ex.com", "Centro");
        cli.setId("cli-1");
        AtivoDocumento atv = new AtivoDocumento("cli-1", "ELETRONICO", "SN-01", "Dell", "XPS", "Notebook",
                new FichaEletronico("SN-01", "i7", "16GB", "512GB", "Linux", "Bivolt", "", ""));
        atv.setId("atv-1");

        AtomicReference<OrdemServicoDocumento> persistido = new AtomicReference<>();
        when(clienteRepositorio.findById("cli-1")).thenReturn(Optional.of(cli));
        when(ativoRepositorio.findById("atv-1")).thenReturn(Optional.of(atv));
        when(ordemRepositorio.findByProtocoloStartingWith(anyString())).thenReturn(List.of());
        when(ordemRepositorio.existsByProtocolo(anyString())).thenReturn(false);
        when(ordemRepositorio.save(any(OrdemServicoDocumento.class))).thenAnswer(inv -> {
            OrdemServicoDocumento d = inv.getArgument(0);
            if (d.getId() == null) {
                d.setId("os-rev-1");
            }
            persistido.set(d);
            return d;
        });
        when(ordemRepositorio.findById("os-rev-1")).thenAnswer(inv -> Optional.ofNullable(persistido.get()));

        // v1: abertura com 1 peca (200.00)
        ItemOrdemEmbutido pecaInicial = new ItemOrdemEmbutido(
                null, null, "PEC-01", "Bateria 6 Celulas", TipoCatalogoItem.PECA,
                "UN", BigDecimal.ONE, new BigDecimal("200.00"), BigDecimal.ZERO);

        OrdemServicoResposta v1 = ordemService.criar(new OrdemServicoRequisicao(
                null, null, "cli-1", "atv-1", null,
                null, null, null, null, null, PrioridadeOS.ALTA,
                "Troca de bateria", "Bateria nao segura carga", "", new BigDecimal("200.00"),
                null, null, List.of(pecaInicial)));

        assertEquals(0, new BigDecimal("200.00").compareTo(v1.valorTotalPecas()));
        assertEquals(0, BigDecimal.ZERO.compareTo(v1.valorTotalServicos()));
        assertEquals(0, new BigDecimal("200.00").compareTo(v1.valorTotalGeral()));
        assertEquals(1, v1.historicoRevisoes().size());
        assertEquals(1, v1.historicoRevisoes().get(0).getVersao());

        // v2: inclusao de mao de obra + desconto na peca => Pecas 180.00 + Servicos 150.00 = 330.00
        ItemOrdemEmbutido pecaAtualizada = new ItemOrdemEmbutido(
                null, null, "PEC-01", "Bateria 6 Celulas", TipoCatalogoItem.PECA,
                "UN", BigDecimal.ONE, new BigDecimal("200.00"), new BigDecimal("20.00"));
        ItemOrdemEmbutido servico = new ItemOrdemEmbutido(
                null, null, "SRV-01", "Instalacao e Calibracao", TipoCatalogoItem.SERVICO,
                "HR", new BigDecimal("1.5"), new BigDecimal("100.00"), BigDecimal.ZERO);

        OrdemServicoResposta v2 = ordemService.atualizarItens(
                "os-rev-1",
                new AtualizarItensOSRequisicao(
                        List.of(pecaAtualizada, servico), "Inclusao de mao de obra", "Tecnico"));

        assertEquals(0, new BigDecimal("180.00").compareTo(v2.valorTotalPecas()));
        assertEquals(0, new BigDecimal("150.00").compareTo(v2.valorTotalServicos()));
        assertEquals(0, new BigDecimal("330.00").compareTo(v2.valorTotalGeral()));
        assertEquals(2, v2.historicoRevisoes().size());

        // Garante imutabilidade da v1 apos atualizacao para v2
        RevisaoOrcamento snapV1 = v2.historicoRevisoes().get(0);
        RevisaoOrcamento snapV2 = v2.historicoRevisoes().get(1);
        assertEquals(1, snapV1.getVersao());
        assertEquals(0, new BigDecimal("200.00").compareTo(snapV1.getValorTotalGeral()));
        assertEquals(1, snapV1.getItensSnapshot().size());
        assertEquals(2, snapV2.getVersao());
        assertEquals(0, new BigDecimal("330.00").compareTo(snapV2.getValorTotalGeral()));
        assertEquals(2, snapV2.getItensSnapshot().size());
        assertThrows(UnsupportedOperationException.class, () -> snapV1.getItensSnapshot().add(servico));

        // v3: mudanca de status para EM_DIAGNOSTICO grava snapshot v3
        OrdemServicoResposta v3 = ordemService.atualizarStatus(
                "os-rev-1",
                new AtualizarStatusOSRequisicao(StatusOrdemServico.EM_DIAGNOSTICO, "Iniciado diagnostico", "Gestor"));

        assertEquals(3, v3.historicoRevisoes().size());
        List<RevisaoOrcamento> revisoes = revisaoService.listarRevisoes("os-rev-1");
        assertEquals(3, revisoes.size());
        assertEquals(StatusOrdemServico.ABERTA, revisoes.get(0).getStatusNoMomento());
        assertEquals(StatusOrdemServico.EM_DIAGNOSTICO, revisoes.get(2).getStatusNoMomento());
        assertEquals(3, revisoes.get(2).getVersao());
    }

    @Test
    @DisplayName("Nao deve duplicar revisao quando os itens, valores e status permanecerem identicos")
    void naoDeveGerarRevisaoDuplicadaSemMudancaEfetiva() {
        OrdemServicoDocumento doc = new OrdemServicoDocumento();
        doc.setId("os-rev-2");
        doc.setStatus(StatusOrdemServico.ABERTA);
        doc.setValorEstimado(new BigDecimal("100.00"));
        doc.setItens(List.of(new ItemOrdemEmbutido(
                null, null, "PEC-02", "Cabo HDMI", TipoCatalogoItem.PECA,
                "UN", BigDecimal.ONE, new BigDecimal("50.00"), BigDecimal.ZERO)));

        revisaoService.registrarRevisaoInicial(doc, "PortalWeb", null);
        assertEquals(1, doc.getHistoricoRevisoes().size());

        RevisaoOrcamentoService.EstadoOrcamento antes = revisaoService.capturarEstado(doc);
        RevisaoOrcamento segunda = revisaoService.registrarSnapshotSeAlterado(
                doc, antes, "REENVIO_IDENTICO", "PortalWeb", null);

        assertEquals(null, segunda);
        assertEquals(1, doc.getHistoricoRevisoes().size());
    }
}
