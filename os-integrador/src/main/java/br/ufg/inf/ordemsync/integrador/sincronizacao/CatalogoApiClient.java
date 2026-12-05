package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.CatalogoCanonico;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Cliente HTTP baseado em {@link HttpClient} (Java 21) para propagar itens do catalogo
 * de pecas e servicos do integrador para {@code /api/v1/catalogo} na {@code os-api}.
 */
public class CatalogoApiClient implements DestinoApiCatalogo {

    private final String urlBase;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o cliente apontando para a URL base da API REST.
     *
     * @param urlBase endereco raiz da API sem barra final
     */
    public CatalogoApiClient(String urlBase) {
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String criar(CatalogoCanonico item) {
        try {
            String corpo = serializarRequisicao(item);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/catalogo"))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao criar item de catalogo na API: "
                                + resposta.body());
            }
            JsonNode json = objectMapper.readTree(resposta.body());
            return json.path("id").asText();
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao criar item de catalogo na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envio de item de catalogo interrompido", e);
        }
    }

    @Override
    public String atualizar(String idMongo, CatalogoCanonico item) {
        try {
            String corpo = serializarRequisicao(item);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/catalogo/" + idMongo))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .PUT(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao atualizar item de catalogo na API: "
                                + resposta.body());
            }
            return idMongo;
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao atualizar item de catalogo na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Atualizacao de item de catalogo interrompida", e);
        }
    }

    @Override
    public Optional<String> buscarIdPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return Optional.empty();
        }
        try {
            String codificado = URLEncoder.encode(codigo.trim(), StandardCharsets.UTF_8);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/catalogo/codigo/" + codificado))
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() == 404) {
                return Optional.empty();
            }
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao consultar codigo no catalogo: "
                                + resposta.body());
            }
            JsonNode json = objectMapper.readTree(resposta.body());
            String id = json.path("id").asText("");
            return id.isBlank() ? Optional.empty() : Optional.of(id);
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao consultar catalogo na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Consulta de catalogo interrompida", e);
        }
    }

    @Override
    public void remover(String idMongo) {
        try {
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/catalogo/" + idMongo))
                    .timeout(Duration.ofSeconds(10))
                    .DELETE()
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 204 && resposta.statusCode() != 404) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao remover item de catalogo na API: "
                                + resposta.body());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao remover item de catalogo na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Remocao de item de catalogo interrompida", e);
        }
    }

    private String serializarRequisicao(CatalogoCanonico item) throws IOException {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("idSql", item.getIdSql());
        mapa.put("codigo", item.getCodigo());
        mapa.put("nome", item.getNome());
        mapa.put("tipo", item.getTipo());
        mapa.put("unidadeMedida", item.getUnidadeMedida());
        mapa.put("valorUnitarioPadrao", item.getValorUnitarioPadrao());
        mapa.put("estoqueAtual", item.getEstoqueAtual());
        return objectMapper.writeValueAsString(mapa);
    }
}
