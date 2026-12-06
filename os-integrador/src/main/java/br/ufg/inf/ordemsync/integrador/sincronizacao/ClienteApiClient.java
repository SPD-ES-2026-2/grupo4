package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.ClienteCanonico;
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
 * Cliente HTTP baseado em {@link HttpClient} (Java 21) para propagar clientes do integrador para a {@code os-api}.
 */
public class ClienteApiClient implements DestinoApiCliente {

    private final String urlBase;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o cliente apontando para a URL base da API REST (ex.: {@code http://localhost:8080}).
     *
     * @param urlBase endereco raiz da API sem barra final
     */
    public ClienteApiClient(String urlBase) {
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Envia {@code POST /api/v1/clientes} e retorna o identificador atribuido pelo MongoDB.
     *
     * @param cliente cliente em formato canonico
     * @return identificador MongoDB retornado pela API
     */
    @Override
    public String criar(ClienteCanonico cliente) {
        try {
            String corpo = serializarRequisicao(cliente);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/clientes"))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao criar cliente na API: " + resposta.body());
            }
            JsonNode json = objectMapper.readTree(resposta.body());
            return json.path("id").asText();
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao criar cliente na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envio de cliente interrompido", e);
        }
    }

    /**
     * Envia {@code PUT /api/v1/clientes/{idMongo}} para atualizar um cliente na API.
     *
     * @param idMongo identificador no MongoDB
     * @param cliente dados canonicos atualizados
     * @return identificador confirmado
     */
    @Override
    public String atualizar(String idMongo, ClienteCanonico cliente) {
        try {
            String corpo = serializarRequisicao(cliente);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/clientes/" + idMongo))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .PUT(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao atualizar cliente na API: " + resposta.body());
            }
            return idMongo;
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao atualizar cliente na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Atualizacao de cliente interrompida", e);
        }
    }

    /**
     * Envia {@code DELETE /api/v1/clientes/{idMongo}} para remover um cliente na API.
     *
     * @param idMongo identificador no MongoDB
     */
    @Override
    public void remover(String idMongo) {
        try {
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/clientes/" + idMongo))
                    .timeout(Duration.ofSeconds(10))
                    .DELETE()
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 204 && resposta.statusCode() != 404) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao remover cliente na API: " + resposta.body());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao remover cliente na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Remocao de cliente interrompida", e);
        }
    }

    private String serializarRequisicao(ClienteCanonico cliente) throws IOException {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("idSql", cliente.getIdSql());
        mapa.put("nome", cliente.getNome());
        mapa.put("documento", cliente.getDocumento());
        mapa.put("telefone", cliente.getTelefone());
        mapa.put("email", cliente.getEmail());
        mapa.put("endereco", cliente.getEndereco());
        return objectMapper.writeValueAsString(mapa);
    }
}
