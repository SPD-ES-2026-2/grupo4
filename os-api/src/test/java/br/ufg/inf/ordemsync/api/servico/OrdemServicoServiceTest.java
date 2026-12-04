package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.AtualizarFichaTecnicaRequisicao;
import br.ufg.inf.ordemsync.api.dto.AtualizarStatusOSRequisicao;
import br.ufg.inf.ordemsync.api.dto.OrdemServicoRequisicao;
import br.ufg.inf.ordemsync.api.dto.OrdemServicoResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.modelo.AtivoDocumento;
import br.ufg.inf.ordemsync.api.modelo.AtributoDinamico;
import br.ufg.inf.ordemsync.api.modelo.ClienteDocumento;
import br.ufg.inf.ordemsync.api.modelo.FichaEletronico;
import br.ufg.inf.ordemsync.api.modelo.FichaServicoGeral;
import br.ufg.inf.ordemsync.api.modelo.MigradorSchemaOS;
import br.ufg.inf.ordemsync.api.modelo.OrdemServicoDocumento;
import br.ufg.inf.ordemsync.api.modelo.PrioridadeOS;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import br.ufg.inf.ordemsync.api.modelo.TecnicoDocumento;
import br.ufg.inf.ordemsync.api.repositorio.AtivoMongoRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do OrdemServicoService (Extended References, MigradorSchemaOS e maquina de estados)")
class OrdemServicoServiceTest {

    @Mock
    private OrdemServicoMongoRepository ordemRepositorio;

    @Mock
    private ClienteMongoRepository clienteRepositorio;

    @Mock
    private AtivoMongoRepository ativoRepositorio;

    @Mock
    private TecnicoMongoRepository tecnicoRepositorio;

    private OrdemServicoService servico;

    @BeforeEach
    void configurar() {
        servico = new OrdemServicoService(
                ordemRepositorio, clienteRepositorio, ativoRepositorio, tecnicoRepositorio, new MigradorSchemaOS());
    }

    @Test
    @DisplayName("Deve criar OS na versao 2 montando Extended References e gerando protocolo sequencial")
    void deveCriarOrdemComExtendedReferencesEVersao2() {
        ClienteDocumento cli = new ClienteDocumento("Ana Costa", "123.456.789-00", "(62) 9999-0000", "ana@ex.com", "Centro");
        cli.setId("cli-1");
        AtivoDocumento atv = new AtivoDocumento("cli-1", "ELETRONICO", "SN-NB-01", "Dell", "Latitude", "Notebook",
                new FichaEletronico("SN-NB-01", "i7", "16GB", "512GB", "Linux", "Bivolt", "Fonte", ""));
        atv.setId("atv-1");
        TecnicoDocumento tec = new TecnicoDocumento("Bruno Silva", "Eletronica", "CFT-123", true);
        tec.setId("tec-1");

        when(clienteRepositorio.findById("cli-1")).thenReturn(Optional.of(cli));
        when(ativoRepositorio.findById("atv-1")).thenReturn(Optional.of(atv));
        when(tecnicoRepositorio.findById("tec-1")).thenReturn(Optional.of(tec));
        when(ordemRepositorio.findByProtocoloStartingWith(anyString())).thenReturn(List.of());
        when(ordemRepositorio.existsByProtocolo(anyString())).thenReturn(false);
        when(ordemRepositorio.save(any(OrdemServicoDocumento.class))).thenAnswer(inv -> {
            OrdemServicoDocumento d = inv.getArgument(0);
            d.setId("os-100");
            return d;
        });

        OrdemServicoRequisicao req = new OrdemServicoRequisicao(
                null, null, "cli-1", "atv-1", "tec-1",
                null, null, null, null, null, PrioridadeOS.ALTA,
                "Troca de teclado", "Teclas sem resposta", "", BigDecimal.valueOf(280), null, null);

        OrdemServicoResposta resposta = servico.criar(req);

        assertEquals("os-100", resposta.id());
        assertEquals(2, resposta.versaoSchema());
        assertEquals(StatusOrdemServico.ABERTA, resposta.status());
        assertEquals("Ana Costa", resposta.cliente().getNome());
        assertEquals("Dell", resposta.ativo().getMarca());
        assertEquals("Bruno Silva", resposta.tecnico().getNome());
        assertInstanceOf(FichaEletronico.class, resposta.fichaTecnica());
        assertEquals(1, resposta.linhaDoTempo().size());
    }

    @Test
    @DisplayName("Deve migrar documento v1 para v2 automaticamente ao consultar por protocolo")
    void deveMigrarAutomaticamenteNaBuscaPorProtocolo() {
        OrdemServicoDocumento legadoV1 = new OrdemServicoDocumento();
        legadoV1.setId("os-legada");
        legadoV1.setProtocolo("OS-2025-0010");
        legadoV1.setStatus(StatusOrdemServico.ABERTA);
        legadoV1.setVersaoSchema(1);

        when(ordemRepositorio.findByProtocolo("OS-2025-0010")).thenReturn(Optional.of(legadoV1));

        OrdemServicoResposta resposta = servico.buscarPorProtocolo("os-2025-0010");

        assertEquals(2, resposta.versaoSchema());
        assertEquals(PrioridadeOS.NORMAL, resposta.prioridade());
        assertEquals("SERVICO_GERAL", resposta.categoria());
        assertEquals(2, resposta.linhaDoTempo().size());
    }

    @Test
    @DisplayName("Deve atualizar ficha tecnica polimorfica e validar transicoes de status no PATCH")
    void deveAtualizarFichaEValidarTransicaoDeStatus() {
        OrdemServicoDocumento doc = new OrdemServicoDocumento();
        doc.setId("os-200");
        doc.setProtocolo("OS-2026-0005");
        doc.setStatus(StatusOrdemServico.ABERTA);
        doc.setVersaoSchema(2);

        when(ordemRepositorio.findById("os-200")).thenReturn(Optional.of(doc));
        when(ordemRepositorio.save(any(OrdemServicoDocumento.class))).thenAnswer(inv -> inv.getArgument(0));

        FichaServicoGeral novaFicha = new FichaServicoGeral(
                List.of(new AtributoDinamico("tensao", "220", "V")), "Teste de carga");
        OrdemServicoResposta comFicha = servico.atualizarFichaTecnica(
                "os-200", new AtualizarFichaTecnicaRequisicao(novaFicha, "SERVICO_GERAL", "Tecnico"));

        assertInstanceOf(FichaServicoGeral.class, comFicha.fichaTecnica());
        assertEquals("SERVICO_GERAL", comFicha.categoria());

        assertThrows(ConflitoNegocioException.class, () -> servico.atualizarStatus(
                "os-200", new AtualizarStatusOSRequisicao(StatusOrdemServico.CONCLUIDA, "Pulo ilegal", "Gestor")));

        OrdemServicoResposta transicionada = servico.atualizarStatus(
                "os-200", new AtualizarStatusOSRequisicao(StatusOrdemServico.EM_DIAGNOSTICO, "Iniciado", "Tecnico"));
        assertEquals(StatusOrdemServico.EM_DIAGNOSTICO, transicionada.status());
        assertNotNull(transicionada.atualizadaEm());
    }
}
