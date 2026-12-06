package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.TemplateCategoriaResposta;
import br.ufg.inf.ordemsync.api.excecao.TratadorExcecoesGlobal;
import br.ufg.inf.ordemsync.api.modelo.CampoTemplate;
import br.ufg.inf.ordemsync.api.servico.TemplateCategoriaService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TemplateCategoriaController.class)
@Import(TratadorExcecoesGlobal.class)
@DisplayName("Testes da camada web TemplateCategoriaController (/api/v1/templates-categoria)")
class TemplateCategoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TemplateCategoriaService templateService;

    @Test
    @DisplayName("Deve listar templates de categoria retornando HTTP 200")
    void deveListarTemplates() throws Exception {
        TemplateCategoriaResposta template = new TemplateCategoriaResposta(
                "tpl-1", "ELETRONICO", "Eletronicos e Informatica", "Checklist TI", true,
                List.of("Testar fonte"), List.of(new CampoTemplate("voltagem", "Voltagem", "V", false)),
                Instant.now(), Instant.now());
        when(templateService.listarTodos()).thenReturn(List.of(template));

        mockMvc.perform(get("/api/v1/templates-categoria").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoCategoria").value("ELETRONICO"))
                .andExpect(jsonPath("$[0].checklistInspecao[0]").value("Testar fonte"));
    }

    @Test
    @DisplayName("Deve criar nova categoria customizada retornando HTTP 201")
    void deveCriarTemplateCustomizado() throws Exception {
        TemplateCategoriaResposta criado = new TemplateCategoriaResposta(
                "tpl-solar", "ENERGIA_SOLAR", "Sistemas Fotovoltaicos", "Paineis e inversores", false,
                List.of("Medir tensao Voc"),
                List.of(new CampoTemplate("potencia_kwp", "Potencia", "kWp", true)),
                Instant.now(), Instant.now());
        when(templateService.criar(any())).thenReturn(criado);

        String corpo = """
                {
                  "codigoCategoria": "ENERGIA_SOLAR",
                  "nomeExibicao": "Sistemas Fotovoltaicos",
                  "descricao": "Paineis e inversores",
                  "checklistInspecao": ["Medir tensao Voc"],
                  "camposTecnicos": [
                    {"chave": "potencia_kwp", "rotulo": "Potencia", "unidade": "kWp", "obrigatorio": true}
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/templates-categoria")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/templates-categoria/tpl-solar")))
                .andExpect(jsonPath("$.codigoCategoria").value("ENERGIA_SOLAR"))
                .andExpect(jsonPath("$.padraoSistema").value(false));
    }
}
