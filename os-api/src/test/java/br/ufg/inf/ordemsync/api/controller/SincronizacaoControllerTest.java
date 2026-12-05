package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.RegistroSincronizacaoResposta;
import br.ufg.inf.ordemsync.api.excecao.TratadorExcecoesGlobal;
import br.ufg.inf.ordemsync.api.servico.RegistroSincronizacaoService;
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

@WebMvcTest(SincronizacaoController.class)
@Import(TratadorExcecoesGlobal.class)
@DisplayName("Testes da camada web SincronizacaoController (/api/v1/sincronizacoes)")
class SincronizacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RegistroSincronizacaoService sincronizacaoService;

    @Test
    @DisplayName("Deve gravar telemetria via POST /api/v1/sincronizacoes e listar em JSON e XML")
    void deveRegistrarEListarTelemetriaSincronizacao() throws Exception {
        RegistroSincronizacaoResposta resposta = new RegistroSincronizacaoResposta(
                "sync-1",
                "ORDEM_SERVICO",
                "ODM_PARA_ORM",
                42,
                "6750a1b2c3d4e5f601020304",
                "ATUALIZACAO",
                "SUCESSO",
                "a1b2c3d4e5f600001111222233334444",
                18L,
                "ordemsync:os:odm-para-orm",
                "Aprovacao do cliente aplicada no SQLite.",
                Instant.now());

        when(sincronizacaoService.registrar(any())).thenReturn(resposta);
        when(sincronizacaoService.listar("ODM_PARA_ORM", null)).thenReturn(List.of(resposta));

        String corpo = """
                {
                  "entidade": "ORDEM_SERVICO",
                  "direcao": "ODM_PARA_ORM",
                  "idSql": 42,
                  "idMongo": "6750a1b2c3d4e5f601020304",
                  "operacao": "ATUALIZACAO",
                  "status": "SUCESSO",
                  "hashConteudo": "a1b2c3d4e5f600001111222233334444",
                  "latenciaMs": 18,
                  "canalRedis": "ordemsync:os:odm-para-orm",
                  "detalhes": "Aprovacao do cliente aplicada no SQLite."
                }
                """;

        mockMvc.perform(post("/api/v1/sincronizacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/sincronizacoes/sync-1")))
                .andExpect(jsonPath("$.direcao").value("ODM_PARA_ORM"))
                .andExpect(jsonPath("$.latenciaMs").value(18));

        mockMvc.perform(get("/api/v1/sincronizacoes")
                        .param("direcao", "ODM_PARA_ORM")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idSql").value(42))
                .andExpect(jsonPath("$[0].idMongo").value("6750a1b2c3d4e5f601020304"));

        mockMvc.perform(get("/api/v1/sincronizacoes")
                        .param("direcao", "ODM_PARA_ORM")
                        .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().string(containsString("<direcao>ODM_PARA_ORM</direcao>")))
                .andExpect(content().string(containsString("<latenciaMs>18</latenciaMs>")));
    }
}
