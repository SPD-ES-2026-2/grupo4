package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.AtivoResposta;
import br.ufg.inf.ordemsync.api.excecao.TratadorExcecoesGlobal;
import br.ufg.inf.ordemsync.api.modelo.AtributoDinamico;
import br.ufg.inf.ordemsync.api.modelo.FichaServicoGeral;
import br.ufg.inf.ordemsync.api.modelo.FichaVeiculo;
import br.ufg.inf.ordemsync.api.servico.AtivoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AtivoController.class)
@Import(TratadorExcecoesGlobal.class)
@DisplayName("Testes da camada web AtivoController (polimorfismo JSON e XML)")
class AtivoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AtivoService ativoService;

    @Test
    @DisplayName("Deve cadastrar ativo com FichaServicoGeral (Attribute Pattern) retornando HTTP 201")
    void deveCriarAtivoComFichaPolimorfica() throws Exception {
        FichaServicoGeral ficha = new FichaServicoGeral(
                List.of(new AtributoDinamico("potencia", "3000", "W")), "Equipamento industrial");
        AtivoResposta resposta = new AtivoResposta(
                "ativo-100", null, "cli-1", null, "SERVICO_GERAL", "PAT-IND-01",
                "WEG", "Motor W22", "Motor trifasico", ficha, Instant.now(), Instant.now());
        when(ativoService.criar(any())).thenReturn(resposta);

        String corpoJson = """
                {
                  "clienteId": "cli-1",
                  "categoria": "SERVICO_GERAL",
                  "identificadorUnico": "PAT-IND-01",
                  "marca": "WEG",
                  "modelo": "Motor W22",
                  "descricaoResumida": "Motor trifasico",
                  "fichaTecnica": {
                    "tipoFicha": "SERVICO_GERAL",
                    "observacoesTecnicas": "Equipamento industrial",
                    "atributos": [
                      {"chave": "potencia", "valor": "3000", "unidade": "W"}
                    ]
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/ativos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpoJson))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/ativos/ativo-100")))
                .andExpect(jsonPath("$.fichaTecnica.tipoFicha").value("SERVICO_GERAL"))
                .andExpect(jsonPath("$.fichaTecnica.atributos[0].chave").value("potencia"));
    }

    @Test
    @DisplayName("Deve negociar resposta em XML ao consultar ativo com FichaVeiculo")
    void deveRetornarAtivoEmXml() throws Exception {
        FichaVeiculo ficha = new FichaVeiculo("ABC1D23", "VIN123", 2024, 15000, "Flex", "Prata", "");
        AtivoResposta resposta = new AtivoResposta(
                "ativo-200", 5, "cli-1", 1, "VEICULO", "ABC1D23",
                "Toyota", "Corolla", "Frota", ficha, Instant.now(), Instant.now());
        when(ativoService.buscarPorId("ativo-200")).thenReturn(resposta);

        mockMvc.perform(get("/api/v1/ativos/ativo-200").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().string(containsString("<identificadorUnico>ABC1D23</identificadorUnico>")))
                .andExpect(content().string(containsString("<placa>ABC1D23</placa>")));
    }
}
