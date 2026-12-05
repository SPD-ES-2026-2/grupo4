package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.MetricasOrdensResposta;
import br.ufg.inf.ordemsync.api.dto.OrdemServicoResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.TratadorExcecoesGlobal;
import br.ufg.inf.ordemsync.api.modelo.AprovacaoCliente;
import br.ufg.inf.ordemsync.api.modelo.AtivoResumo;
import br.ufg.inf.ordemsync.api.modelo.AtributoDinamico;
import br.ufg.inf.ordemsync.api.modelo.ClienteResumo;
import br.ufg.inf.ordemsync.api.modelo.EventoLinhaTempo;
import br.ufg.inf.ordemsync.api.modelo.FichaServicoGeral;
import br.ufg.inf.ordemsync.api.modelo.ItemOrdemEmbutido;
import br.ufg.inf.ordemsync.api.modelo.PrioridadeOS;
import br.ufg.inf.ordemsync.api.modelo.RevisaoOrcamento;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import br.ufg.inf.ordemsync.api.modelo.TipoCatalogoItem;
import br.ufg.inf.ordemsync.api.servico.MetricasOrdensService;
import br.ufg.inf.ordemsync.api.servico.OrdemServicoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrdemServicoController.class)
@Import(TratadorExcecoesGlobal.class)
@DisplayName("Testes da camada web OrdemServicoController (/api/v1/ordens-servico)")
class OrdemServicoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrdemServicoService ordemServicoService;

    @MockitoBean
    private MetricasOrdensService metricasOrdensService;

    @Test
    @DisplayName("Deve abrir OS via POST retornando HTTP 201 com versaoSchema=2")
    void deveCriarOrdemServico() throws Exception {
        OrdemServicoResposta resposta = construirRespostaExemplo("os-1", "OS-2026-0001", StatusOrdemServico.ABERTA);
        when(ordemServicoService.criar(any())).thenReturn(resposta);

        String corpo = """
                {
                  "clienteId": "cli-1",
                  "ativoId": "atv-1",
                  "prioridade": "ALTA",
                  "titulo": "Manutencao de inversor solar",
                  "problemaRelatado": "Erro de isolamento na string 1",
                  "valorEstimado": 850.00
                }
                """;

        mockMvc.perform(post("/api/v1/ordens-servico")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/ordens-servico/os-1")))
                .andExpect(jsonPath("$.protocolo").value("OS-2026-0001"))
                .andExpect(jsonPath("$.versaoSchema").value(2));
    }

    @Test
    @DisplayName("Deve consultar OS por protocolo e por ID negociando JSON e XML (Accept: application/xml)")
    void deveConsultarPorProtocoloEIdEmJsonEXml() throws Exception {
        OrdemServicoResposta resposta = construirRespostaExemplo("os-2", "OS-2026-0002", StatusOrdemServico.EM_DIAGNOSTICO);
        when(ordemServicoService.buscarPorProtocolo("OS-2026-0002")).thenReturn(resposta);
        when(ordemServicoService.buscarPorId("os-2")).thenReturn(resposta);

        mockMvc.perform(get("/api/v1/ordens-servico/protocolo/OS-2026-0002")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.protocolo").value("OS-2026-0002"))
                .andExpect(jsonPath("$.cliente.nome").value("Maria Silva"))
                .andExpect(jsonPath("$.valorTotalGeral").value(550.00));

        mockMvc.perform(get("/api/v1/ordens-servico/protocolo/OS-2026-0002")
                        .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().string(containsString("<protocolo>OS-2026-0002</protocolo>")))
                .andExpect(content().string(containsString("<valorTotalGeral>550.00</valorTotalGeral>")));

        mockMvc.perform(get("/api/v1/ordens-servico/os-2")
                        .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().string(containsString("<valorTotalPecas>350.00</valorTotalPecas>")))
                .andExpect(content().string(containsString("<valorTotalServicos>200.00</valorTotalServicos>")));
    }

    @Test
    @DisplayName("Deve atualizar itens via PUT /{id}/itens e expor historico imutavel via GET /{id}/revisoes em JSON e XML")
    void deveAtualizarItensEListarRevisoesEmJsonEXml() throws Exception {
        OrdemServicoResposta resposta = construirRespostaExemplo("os-5", "OS-2026-0005", StatusOrdemServico.AGUARDANDO_APROVACAO);
        when(ordemServicoService.atualizarItens(eq("os-5"), any())).thenReturn(resposta);
        when(ordemServicoService.listarRevisoes("os-5")).thenReturn(resposta.historicoRevisoes());

        String corpoItens = """
                {
                  "motivo": "Revisao com peca adicional",
                  "autor": "Gestor",
                  "itens": [
                    {
                      "codigo": "PEC-INV",
                      "nome": "Modulo IGBT",
                      "tipo": "PECA",
                      "unidadeMedida": "UN",
                      "quantidade": 1,
                      "valorUnitario": 350.00,
                      "desconto": 0.00
                    },
                    {
                      "codigo": "SRV-01",
                      "nome": "Mao de obra especializada",
                      "tipo": "SERVICO",
                      "unidadeMedida": "HR",
                      "quantidade": 2,
                      "valorUnitario": 100.00,
                      "desconto": 0.00
                    }
                  ]
                }
                """;

        mockMvc.perform(put("/api/v1/ordens-servico/os-5/itens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpoItens))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorTotalPecas").value(350.00))
                .andExpect(jsonPath("$.valorTotalServicos").value(200.00))
                .andExpect(jsonPath("$.valorTotalGeral").value(550.00))
                .andExpect(jsonPath("$.historicoRevisoes[0].versao").value(1));

        mockMvc.perform(get("/api/v1/ordens-servico/os-5/revisoes")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].versao").value(1))
                .andExpect(jsonPath("$[0].valorTotalGeral").value(550.00));

        mockMvc.perform(get("/api/v1/ordens-servico/os-5/revisoes")
                        .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().string(containsString("<versao>1</versao>")))
                .andExpect(content().string(containsString("<valorTotalGeral>550.00</valorTotalGeral>")));
    }

    @Test
    @DisplayName("Deve atualizar ficha tecnica via PATCH /{id}/ficha-tecnica")
    void deveAtualizarFichaTecnica() throws Exception {
        OrdemServicoResposta resposta = construirRespostaExemplo("os-3", "OS-2026-0003", StatusOrdemServico.EM_DIAGNOSTICO);
        when(ordemServicoService.atualizarFichaTecnica(eq("os-3"), any())).thenReturn(resposta);

        String corpo = """
                {
                  "categoria": "SERVICO_GERAL",
                  "autor": "Tecnico",
                  "fichaTecnica": {
                    "tipoFicha": "SERVICO_GERAL",
                    "observacoesTecnicas": "Inspecao concluida",
                    "atributos": [
                      {"chave": "potencia", "valor": "5.5", "unidade": "kWp"}
                    ]
                  }
                }
                """;

        mockMvc.perform(patch("/api/v1/ordens-servico/os-3/ficha-tecnica")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fichaTecnica.tipoFicha").value("SERVICO_GERAL"))
                .andExpect(jsonPath("$.fichaTecnica.atributos[0].chave").value("potencia"));
    }

    @Test
    @DisplayName("Deve retornar HTTP 409 ProblemDetail ao tentar transicao de status invalida via PATCH /{id}/status")
    void deveRetornarConflitoQuandoTransicaoStatusInvalida() throws Exception {
        when(ordemServicoService.atualizarStatus(eq("os-4"), any()))
                .thenThrow(new ConflitoNegocioException("Transicao de status invalida."));

        mockMvc.perform(patch("/api/v1/ordens-servico/os-4/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CONCLUIDA\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflito de regra de negocio"));
    }

    @Test
    @DisplayName("Deve registrar aprovacao do cliente via PATCH /{id}/aprovacao-cliente e retornar metricas em GET /metricas")
    void deveRegistrarAprovacaoClienteEExporMetricas() throws Exception {
        OrdemServicoResposta respostaAprovada = construirRespostaExemplo(
                "os-6", "OS-2026-0006", StatusOrdemServico.EM_EXECUCAO,
                new AprovacaoCliente(true, "Pode executar o servico.", "Maria Silva", 1, Instant.now()));
        when(ordemServicoService.registrarAprovacaoCliente(eq("os-6"), any())).thenReturn(respostaAprovada);

        MetricasOrdensResposta metricas = new MetricasOrdensResposta(
                10L,
                Map.of("ABERTA", 2L, "EM_EXECUCAO", 3L, "CONCLUIDA", 5L),
                new BigDecimal("4850.00"),
                new BigDecimal("2900.00"),
                4L,
                3L,
                1L,
                75.0);
        when(metricasOrdensService.calcularMetricas()).thenReturn(metricas);

        mockMvc.perform(patch("/api/v1/ordens-servico/os-6/aprovacao-cliente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "aprovado": true,
                                  "comentario": "Pode executar o servico.",
                                  "nomeCliente": "Maria Silva"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_EXECUCAO"))
                .andExpect(jsonPath("$.aprovacaoCliente.aprovado").value(true))
                .andExpect(jsonPath("$.aprovacaoCliente.comentario").value("Pode executar o servico."));

        mockMvc.perform(get("/api/v1/ordens-servico/metricas")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrdens").value(10))
                .andExpect(jsonPath("$.faturamentoPrevisto").value(4850.00))
                .andExpect(jsonPath("$.taxaAprovacao").value(75.0));
    }

    private OrdemServicoResposta construirRespostaExemplo(String id, String protocolo, StatusOrdemServico status) {
        return construirRespostaExemplo(id, protocolo, status, null);
    }

    private OrdemServicoResposta construirRespostaExemplo(
            String id, String protocolo, StatusOrdemServico status, AprovacaoCliente aprovacaoCliente) {
        FichaServicoGeral ficha = new FichaServicoGeral(
                List.of(new AtributoDinamico("potencia", "5.5", "kWp")), "Inspecao concluida");
        ItemOrdemEmbutido peca = new ItemOrdemEmbutido(
                "cat-1", null, "PEC-INV", "Modulo IGBT", TipoCatalogoItem.PECA,
                "UN", BigDecimal.ONE, new BigDecimal("350.00"), BigDecimal.ZERO);
        ItemOrdemEmbutido servico = new ItemOrdemEmbutido(
                "cat-2", null, "SRV-01", "Mao de obra especializada", TipoCatalogoItem.SERVICO,
                "HR", new BigDecimal("2"), new BigDecimal("100.00"), BigDecimal.ZERO);
        List<ItemOrdemEmbutido> itens = List.of(peca, servico);
        RevisaoOrcamento rev1 = new RevisaoOrcamento(
                1,
                Instant.now(),
                "PortalWeb",
                "ABERTURA",
                status,
                new BigDecimal("850.00"),
                new BigDecimal("350.00"),
                new BigDecimal("200.00"),
                new BigDecimal("550.00"),
                itens);
        return new OrdemServicoResposta(
                id,
                null,
                protocolo,
                status,
                PrioridadeOS.ALTA,
                "SERVICO_GERAL",
                "Manutencao de inversor solar",
                "Erro de isolamento na string 1",
                "",
                new BigDecimal("850.00"),
                new BigDecimal("350.00"),
                new BigDecimal("200.00"),
                new BigDecimal("550.00"),
                new ClienteResumo("cli-1", null, "Maria Silva", "123.456.789-00", "(62) 9999-1111"),
                new AtivoResumo("atv-1", null, "SERVICO_GERAL", "INV-01", "Fronius", "Primo"),
                null,
                ficha,
                null,
                aprovacaoCliente,
                itens,
                List.of(rev1),
                List.of(new EventoLinhaTempo(Instant.now(), "ABERTURA", null, status.name(), "Aberta", "PortalWeb")),
                2,
                Instant.now(),
                Instant.now(),
                null);
    }
}
