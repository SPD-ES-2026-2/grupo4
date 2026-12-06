package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.CatalogoItemResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.TratadorExcecoesGlobal;
import br.ufg.inf.ordemsync.api.modelo.TipoCatalogoItem;
import br.ufg.inf.ordemsync.api.servico.CatalogoItemService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CatalogoItemController.class)
@Import(TratadorExcecoesGlobal.class)
@DisplayName("Testes da camada web CatalogoItemController (/api/v1/catalogo)")
class CatalogoItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogoItemService catalogoItemService;

    @Test
    @DisplayName("Deve cadastrar item no catalogo via POST retornando HTTP 201")
    void deveCriarItemCatalogo() throws Exception {
        CatalogoItemResposta resposta = new CatalogoItemResposta(
                "cat-1", null, "PEC-001", "Fonte 600W", TipoCatalogoItem.PECA,
                "UN", new BigDecimal("299.90"), 10, Instant.now(), Instant.now());
        when(catalogoItemService.criar(any())).thenReturn(resposta);

        String corpo = """
                {
                  "codigo": "PEC-001",
                  "nome": "Fonte 600W",
                  "tipo": "PECA",
                  "unidadeMedida": "UN",
                  "valorUnitarioPadrao": 299.90,
                  "estoqueAtual": 10
                }
                """;

        mockMvc.perform(post("/api/v1/catalogo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/catalogo/cat-1")))
                .andExpect(jsonPath("$.codigo").value("PEC-001"))
                .andExpect(jsonPath("$.tipo").value("PECA"));
    }

    @Test
    @DisplayName("Deve listar catalogo negociando JSON e XML (Accept: application/xml)")
    void deveListarCatalogoEmJsonEXml() throws Exception {
        CatalogoItemResposta item = new CatalogoItemResposta(
                "cat-2", null, "SRV-010", "Diagnostico Tecnico", TipoCatalogoItem.SERVICO,
                "HR", new BigDecimal("120.00"), 0, Instant.now(), Instant.now());
        when(catalogoItemService.listar(null, null)).thenReturn(List.of(item));

        mockMvc.perform(get("/api/v1/catalogo").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("SRV-010"));

        mockMvc.perform(get("/api/v1/catalogo").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().string(containsString("<codigo>SRV-010</codigo>")));
    }

    @Test
    @DisplayName("Deve retornar HTTP 409 ao tentar cadastrar codigo duplicado no catalogo")
    void deveRetornarConflitoQuandoCodigoDuplicado() throws Exception {
        when(catalogoItemService.criar(any()))
                .thenThrow(new ConflitoNegocioException("Codigo duplicado."));

        String corpo = """
                {
                  "codigo": "PEC-001",
                  "nome": "Fonte",
                  "tipo": "PECA",
                  "unidadeMedida": "UN",
                  "valorUnitarioPadrao": 100.00,
                  "estoqueAtual": 1
                }
                """;

        mockMvc.perform(post("/api/v1/catalogo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflito de regra de negocio"));
    }
}
