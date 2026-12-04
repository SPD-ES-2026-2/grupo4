package br.ufg.inf.ordemsync.integrador.sincronizacao;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Cliente HTTP baseado em {@link HttpClient} (Java 21) que envia registros de telemetria
 * (latencia, direcao entre ORM e ODM, hash anti-loop e correlacao de IDs) para
 * {@code POST /api/v1/sincronizacoes} na {@code os-api}.
 */
public class TelemetriaSincronizacaoApiClient implements DestinoTelemetriaSincronizacao {

    private static final Logger LOGGER = LoggerFactory.getLogger(TelemetriaSincronizacaoApiClient.class);

    private final String urlBase;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o cliente apontando para a URL base da {@code os-api}.
     *
     * @param urlBase endereco raiz da API sem barra final
     */
    public TelemetriaSincronizacaoApiClient(String urlBase) {
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Envia o registro de telemetria via {@code POST /api/v1/sincronizacoes}, registrando
     * aviso em caso de indisponibilidade sem interromper o fluxo principal de sincronizacao.
     *
     * @param registro dados de telemetria medidos pelo integrador
     */
    @Override
    public void registrar(RegistroTelemetria registro) {
        if (registro == null) {
            return;
        }
        try {
            String corpo = objectMapper.writeValueAsString(registro);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/sincronizacoes"))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(5))
                    .POST(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                LOGGER.warn("Falha HTTP {} ao registrar telemetria de sincronizacao: {}",
                        resposta.statusCode(), resposta.body());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.warn("Envio de telemetria interrompido: {}", e.getMessage());
        } catch (Exception e) {
            LOGGER.warn("Nao foi possivel enviar telemetria para {}/api/v1/sincronizacoes: {}",
                    urlBase, e.getMessage());
        }
    }
}
