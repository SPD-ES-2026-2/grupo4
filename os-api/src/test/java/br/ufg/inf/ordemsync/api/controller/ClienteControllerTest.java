package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.ClienteResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.RecursoNaoEncontradoException;
import br.ufg.inf.ordemsync.api.excecao.TratadorExcecoesGlobal;
import br.ufg.inf.ordemsync.api.servico.ClienteService;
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
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ClienteController.class)
@Import(TratadorExcecoesGlobal.class)
@DisplayName("Testes da camada web ClienteController (JSON, XML e ProblemDetail)")
class ClienteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClienteService clienteService;

    @Test
    @DisplayName("Deve listar clientes em formato JSON")
    void deveListarClientesEmJson() throws Exception {
        ClienteResposta resposta = new ClienteResposta(
                "6750abc123", 1, "Helena Costa", "123.456.789-00",
                "(62) 99999-1111", "helena@exemplo.com", "Goiania",
                Instant.parse("2026-12-01T12:00:00Z"),
                Instant.parse("2026-12-01T12:00:00Z"));
        when(clienteService.listar(null)).thenReturn(List.of(resposta));

        mockMvc.perform(get("/api/v1/clientes").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value("6750abc123"))
                .andExpect(jsonPath("$[0].nome").value("Helena Costa"));
    }

    @Test
    @DisplayName("Deve negociar resposta em XML quando cliente enviar Accept application/xml")
    void deveRetornarClienteEmXml() throws Exception {
        ClienteResposta resposta = new ClienteResposta(
                "6750abc123", 2, "Pedro Alvares", "987.654.321-00",
                "(62) 98888-2222", "pedro@exemplo.com", "Anapolis",
                Instant.parse("2026-12-01T12:00:00Z"),
                Instant.parse("2026-12-01T12:00:00Z"));
        when(clienteService.buscarPorId("6750abc123")).thenReturn(resposta);

        mockMvc.perform(get("/api/v1/clientes/6750abc123").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(content().string(containsString("<nome>Pedro Alvares</nome>")))
                .andExpect(content().string(containsString("<documento>987.654.321-00</documento>")));
    }

    @Test
    @DisplayName("Deve criar cliente retornando HTTP 201 e cabecalho Location")
    void deveCriarClienteRetornando201() throws Exception {
        ClienteResposta criado = new ClienteResposta(
                "novo-id-123", null, "Joana Prado", "111.222.333-44",
                "(62) 97777-5555", "joana@exemplo.com", "Setor Sul",
                Instant.now(), Instant.now());
        when(clienteService.criar(any())).thenReturn(criado);

        String corpoJson = """
                {
                  "nome": "Joana Prado",
                  "documento": "111.222.333-44",
                  "telefone": "(62) 97777-5555",
                  "email": "joana@exemplo.com",
                  "endereco": "Setor Sul"
                }
                """;

        mockMvc.perform(post("/api/v1/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpoJson))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/clientes/novo-id-123")))
                .andExpect(jsonPath("$.id").value("novo-id-123"));
    }

    @Test
    @DisplayName("Deve retornar HTTP 400 com ProblemDetail quando campos obrigatorios faltarem")
    void deveRetornarProblemDetailNaValidacao() throws Exception {
        String corpoInvalido = """
                {
                  "nome": "",
                  "documento": "",
                  "email": "email-invalido"
                }
                """;

        mockMvc.perform(post("/api/v1/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpoInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados de entrada invalidos"))
                .andExpect(jsonPath("$.erros.nome").exists())
                .andExpect(jsonPath("$.erros.documento").exists())
                .andExpect(jsonPath("$.erros.email").exists());
    }

    @Test
    @DisplayName("Deve retornar HTTP 404 com ProblemDetail quando cliente nao for encontrado")
    void deveRetornar404QuandoNaoEncontrado() throws Exception {
        when(clienteService.buscarPorId("nao-existe"))
                .thenThrow(new RecursoNaoEncontradoException("Cliente nao encontrado com ID: nao-existe"));

        mockMvc.perform(get("/api/v1/clientes/nao-existe").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso nao encontrado"))
                .andExpect(jsonPath("$.detail").value("Cliente nao encontrado com ID: nao-existe"));
    }

    @Test
    @DisplayName("Deve retornar HTTP 409 com ProblemDetail quando documento conflitar")
    void deveRetornar409QuandoDocumentoDuplicado() throws Exception {
        when(clienteService.criar(any()))
                .thenThrow(new ConflitoNegocioException("Ja existe um cliente cadastrado com o documento: 111.222.333-44"));

        String corpo = """
                {
                  "nome": "Duplicado",
                  "documento": "111.222.333-44"
                }
                """;

        mockMvc.perform(post("/api/v1/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflito de regra de negocio"));
    }

    @Test
    @DisplayName("Deve retornar HTTP 204 ao remover cliente existente")
    void deveRemoverClienteComSucesso() throws Exception {
        doNothing().when(clienteService).remover("id-remover");

        mockMvc.perform(delete("/api/v1/clientes/id-remover"))
                .andExpect(status().isNoContent());
    }
}
