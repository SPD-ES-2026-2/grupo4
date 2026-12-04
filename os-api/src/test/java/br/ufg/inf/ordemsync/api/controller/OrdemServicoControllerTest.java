package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.OrdemServicoResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.TratadorExcecoesGlobal;
import br.ufg.inf.ordemsync.api.modelo.AtivoResumo;
import br.ufg.inf.ordemsync.api.modelo.AtributoDinamico;
import br.ufg.inf.ordemsync.api.modelo.ClienteResumo;
import br.ufg.inf.ordemsync.api.modelo.EventoLinhaTempo;
import br.ufg.inf.ordemsync.api.modelo.FichaServicoGeral;
import br.ufg.inf.ordemsync.api.modelo.PrioridadeOS;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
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

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
    @DisplayName("Deve consultar OS por protocolo em JSON e XML")
    void deveConsultarPorProtocoloEmJsonEXml() throws Exception {
        OrdemServicoResposta resposta = construirRespostaExemplo("os-2", "OS-2026-0002", StatusOrdemServico.EM_DIAGNOSTICO);
        when(ordemServicoService.buscarPorProtocolo("OS-2026-0002")).thenReturn(resposta);

        mockMvc.perform(get("/api/v1/ordens-servico/protocolo/OS-2026-0002")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.protocolo").value("OS-2026-0002"))
                .andExpect(jsonPath("$.cliente.nome").value("Maria Silva"));

        mockMvc.perform(get("/api/v1/ordens-servico/protocolo/OS-2026-0002")
                        .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().string(containsString("<protocolo>OS-2026-0002</protocolo>")));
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

    private OrdemServicoResposta construirRespostaExemplo(String id, String protocolo, StatusOrdemServico status) {
        FichaServicoGeral ficha = new FichaServicoGeral(
                List.of(new AtributoDinamico("potencia", "5.5", "kWp")), "Inspecao concluida");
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
                BigDecimal.valueOf(850),
                new ClienteResumo("cli-1", null, "Maria Silva", "123.456.789-00", "(62) 9999-1111"),
                new AtivoResumo("atv-1", null, "SERVICO_GERAL", "INV-01", "Fronius", "Primo"),
                null,
                ficha,
                null,
                List.of(new EventoLinhaTempo(Instant.now(), "ABERTURA", null, status.name(), "Aberta", "PortalWeb")),
                2,
                Instant.now(),
                Instant.now(),
                null);
    }
}
