package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.AtivoCanonico;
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
 * Cliente HTTP baseado em {@link HttpClient} (Java 21) para propagar ativos do integrador para a {@code os-api}.
 */
public class AtivoApiClient implements DestinoApiAtivo {

    private final String urlBase;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o cliente apontando para a URL base da API REST.
     *
     * @param urlBase endereco raiz da API sem barra final
     */
    public AtivoApiClient(String urlBase) {
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Envia {@code POST /api/v1/ativos} e retorna o identificador atribuido pelo MongoDB.
     *
     * @param ativo ativo em formato canonico
     * @return identificador MongoDB retornado pela API
     */
    @Override
    public String criar(AtivoCanonico ativo) {
        try {
            String corpo = serializarRequisicao(ativo);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/ativos"))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao criar ativo na API: " + resposta.body());
            }
            JsonNode json = objectMapper.readTree(resposta.body());
            return json.path("id").asText();
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao criar ativo na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envio de ativo interrompido", e);
        }
    }

    /**
     * Envia {@code PUT /api/v1/ativos/{idMongo}} para atualizar um ativo na API.
     *
     * @param idMongo identificador no MongoDB
     * @param ativo   dados canonicos atualizados
     * @return identificador confirmado
     */
    @Override
    public String atualizar(String idMongo, AtivoCanonico ativo) {
        try {
            String corpo = serializarRequisicao(ativo);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/ativos/" + idMongo))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .PUT(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao atualizar ativo na API: " + resposta.body());
            }
            return idMongo;
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao atualizar ativo na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Atualizacao de ativo interrompida", e);
        }
    }

    /**
     * Envia {@code DELETE /api/v1/ativos/{idMongo}} para remover um ativo na API.
     *
     * @param idMongo identificador no MongoDB
     */
    @Override
    public void remover(String idMongo) {
        try {
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/ativos/" + idMongo))
                    .timeout(Duration.ofSeconds(10))
                    .DELETE()
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 204 && resposta.statusCode() != 404) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao remover ativo na API: " + resposta.body());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao remover ativo na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Remocao de ativo interrompida", e);
        }
    }

    private String serializarRequisicao(AtivoCanonico ativo) throws IOException {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("idSql", ativo.getIdSql());
        mapa.put("clienteId", ativo.getClienteIdMongo());
        mapa.put("clienteIdSql", ativo.getClienteIdSql());
        mapa.put("categoria", ativo.getCategoria());
        mapa.put("identificadorUnico", ativo.getIdentificadorUnico());
        mapa.put("marca", ativo.getMarca());
        mapa.put("modelo", ativo.getModelo());
        mapa.put("descricaoResumida", ativo.getDescricaoResumida());
        return objectMapper.writeValueAsString(mapa);
    }
}
