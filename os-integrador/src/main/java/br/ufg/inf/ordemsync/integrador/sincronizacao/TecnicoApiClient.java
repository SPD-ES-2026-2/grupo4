package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.TecnicoCanonico;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cliente HTTP baseado em {@link HttpClient} (Java 21) para propagar tecnicos do integrador para a {@code os-api}.
 */
public class TecnicoApiClient implements DestinoApiTecnico {

    private final String urlBase;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o cliente apontando para a URL base da API REST.
     *
     * @param urlBase endereco raiz da API sem barra final
     */
    public TecnicoApiClient(String urlBase) {
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Envia {@code POST /api/v1/tecnicos} e retorna o identificador atribuido pelo MongoDB.
     *
     * @param tecnico tecnico em formato canonico
     * @return identificador MongoDB retornado pela API
     */
    @Override
    public String criar(TecnicoCanonico tecnico) {
        try {
            String corpo = serializarRequisicao(tecnico);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/tecnicos"))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao criar tecnico na API: " + resposta.body());
            }
            JsonNode json = objectMapper.readTree(resposta.body());
            return json.path("id").asText();
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao criar tecnico na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envio de tecnico interrompido", e);
        }
    }

    /**
     * Envia {@code PUT /api/v1/tecnicos/{idMongo}} para atualizar um tecnico na API.
     *
     * @param idMongo identificador no MongoDB
     * @param tecnico dados canonicos atualizados
     * @return identificador confirmado
     */
    @Override
    public String atualizar(String idMongo, TecnicoCanonico tecnico) {
        try {
            String corpo = serializarRequisicao(tecnico);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/tecnicos/" + idMongo))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .PUT(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao atualizar tecnico na API: " + resposta.body());
            }
            return idMongo;
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao atualizar tecnico na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Atualizacao de tecnico interrompida", e);
        }
    }

    /**
     * Envia {@code DELETE /api/v1/tecnicos/{idMongo}} para remover um tecnico na API.
     *
     * @param idMongo identificador no MongoDB
     */
    @Override
    public void remover(String idMongo) {
        try {
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/tecnicos/" + idMongo))
                    .timeout(Duration.ofSeconds(10))
                    .DELETE()
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 204 && resposta.statusCode() != 404) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao remover tecnico na API: " + resposta.body());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao remover tecnico na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Remocao de tecnico interrompida", e);
        }
    }

    private String serializarRequisicao(TecnicoCanonico tecnico) throws IOException {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("idSql", tecnico.getIdSql());
        mapa.put("nome", tecnico.getNome());
        mapa.put("especialidade", tecnico.getEspecialidade());
        mapa.put("registroProfissional", tecnico.getRegistroProfissional());
        mapa.put("ativo", tecnico.isAtivo());
        return objectMapper.writeValueAsString(mapa);
    }
}
