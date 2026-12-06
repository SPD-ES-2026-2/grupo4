package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.OrdemServicoCanonica;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Cliente HTTP baseado em {@link HttpClient} (Java 21) para efetuar upsert, consulta por protocolo
 * e remocao de ordens de servico na API REST {@code os-api}.
 */
public class OrdemServicoApiClient implements DestinoApiOrdemServico {

    private final String urlBase;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o cliente apontando para a URL base da {@code os-api}.
     *
     * @param urlBase endereco raiz da API sem barra final
     */
    public OrdemServicoApiClient(String urlBase) {
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Envia {@code POST /api/v1/ordens-servico} e retorna o ObjectId criado no MongoDB.
     *
     * @param ordem ordem de servico canonica
     * @return ObjectId MongoDB
     */
    @Override
    public String criar(OrdemServicoCanonica ordem) {
        try {
            String corpo = serializarRequisicao(ordem);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/ordens-servico"))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao criar OS na API: " + resposta.body());
            }
            JsonNode json = objectMapper.readTree(resposta.body());
            return json.path("id").asText();
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao criar OS na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envio de OS interrompido", e);
        }
    }

    /**
     * Envia {@code PUT /api/v1/ordens-servico/{idMongo}} para atualizar uma OS existente na API.
     *
     * @param idMongo identificador da ordem no MongoDB
     * @param ordem   dados canonicos atualizados
     * @return identificador confirmado
     */
    @Override
    public String atualizar(String idMongo, OrdemServicoCanonica ordem) {
        try {
            String corpo = serializarRequisicao(ordem);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/ordens-servico/" + idMongo))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .PUT(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao atualizar OS na API: " + resposta.body());
            }
            return idMongo;
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao atualizar OS na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Atualizacao de OS interrompida", e);
        }
    }

    /**
     * Consulta {@code GET /api/v1/ordens-servico/protocolo/{protocolo}} retornando o ObjectId caso exista.
     *
     * @param protocolo codigo de protocolo da ordem
     * @return {@link Optional} com o ID MongoDB encontrado ou vazio em caso de HTTP 404
     */
    @Override
    public Optional<String> buscarIdPorProtocolo(String protocolo) {
        if (protocolo == null || protocolo.isBlank()) {
            return Optional.empty();
        }
        try {
            String codigoCodificado = URLEncoder.encode(protocolo.trim(), StandardCharsets.UTF_8);
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/ordens-servico/protocolo/" + codigoCodificado))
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
                        "Falha HTTP " + resposta.statusCode() + " ao consultar protocolo na API: " + resposta.body());
            }
            JsonNode json = objectMapper.readTree(resposta.body());
            String id = json.path("id").asText("");
            return id.isBlank() ? Optional.empty() : Optional.of(id);
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao consultar protocolo na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Consulta de protocolo interrompida", e);
        }
    }

    /**
     * Envia {@code DELETE /api/v1/ordens-servico/{idMongo}} para remover uma OS na API.
     *
     * @param idMongo identificador da ordem no MongoDB
     */
    @Override
    public void remover(String idMongo) {
        try {
            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(urlBase + "/api/v1/ordens-servico/" + idMongo))
                    .timeout(Duration.ofSeconds(10))
                    .DELETE()
                    .build();

            HttpResponse<String> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 204 && resposta.statusCode() != 404) {
                throw new IllegalStateException(
                        "Falha HTTP " + resposta.statusCode() + " ao remover OS na API: " + resposta.body());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro de comunicacao ao remover OS na os-api", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Remocao de OS interrompida", e);
        }
    }

    private String serializarRequisicao(OrdemServicoCanonica ordem) throws IOException {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("idSql", ordem.getIdSql());
        mapa.put("protocolo", ordem.getProtocolo());
        if (ordem.getClienteIdMongo() != null && !ordem.getClienteIdMongo().isBlank()) {
            mapa.put("clienteId", ordem.getClienteIdMongo());
        }
        if (ordem.getAtivoIdMongo() != null && !ordem.getAtivoIdMongo().isBlank()) {
            mapa.put("ativoId", ordem.getAtivoIdMongo());
        }
        if (ordem.getTecnicoIdMongo() != null && !ordem.getTecnicoIdMongo().isBlank()) {
            mapa.put("tecnicoId", ordem.getTecnicoIdMongo());
        }

        Map<String, Object> clienteResumo = new LinkedHashMap<>();
        clienteResumo.put("id", ordem.getClienteIdMongo());
        clienteResumo.put("idSql", ordem.getClienteIdSql());
        clienteResumo.put("nome", ordem.getClienteNome());
        clienteResumo.put("documento", ordem.getClienteDocumento());
        clienteResumo.put("telefone", ordem.getClienteTelefone());
        mapa.put("cliente", clienteResumo);

        Map<String, Object> ativoResumo = new LinkedHashMap<>();
        ativoResumo.put("id", ordem.getAtivoIdMongo());
        ativoResumo.put("idSql", ordem.getAtivoIdSql());
        ativoResumo.put("categoria", ordem.getCategoria());
        ativoResumo.put("identificadorUnico", ordem.getAtivoIdentificadorUnico());
        ativoResumo.put("marca", ordem.getAtivoMarca());
        ativoResumo.put("modelo", ordem.getAtivoModelo());
        mapa.put("ativo", ativoResumo);

        if (ordem.getTecnicoNome() != null || ordem.getTecnicoIdMongo() != null) {
            Map<String, Object> tecnicoResumo = new LinkedHashMap<>();
            tecnicoResumo.put("id", ordem.getTecnicoIdMongo());
            tecnicoResumo.put("idSql", ordem.getTecnicoIdSql());
            tecnicoResumo.put("nome", ordem.getTecnicoNome());
            tecnicoResumo.put("especialidade", ordem.getTecnicoEspecialidade());
            tecnicoResumo.put("registroProfissional", ordem.getTecnicoRegistroProfissional());
            mapa.put("tecnico", tecnicoResumo);
        }

        mapa.put("categoria", ordem.getCategoria());
        mapa.put("status", ordem.getStatus());
        mapa.put("prioridade", ordem.getPrioridade());
        mapa.put("titulo", ordem.getTitulo());
        mapa.put("problemaRelatado", ordem.getProblemaRelatado());
        mapa.put("observacoes", ordem.getObservacoes());
        mapa.put("valorEstimado", ordem.getValorEstimado());

        if (ordem.getLaudoTecnico() != null) {
            Map<String, Object> laudo = new LinkedHashMap<>();
            laudo.put("diagnostico", ordem.getLaudoTecnico().getDiagnostico());
            laudo.put("causaRaiz", ordem.getLaudoTecnico().getCausaRaiz());
            laudo.put("solucao", ordem.getLaudoTecnico().getSolucao());
            laudo.put("garantiaDias", ordem.getLaudoTecnico().getGarantiaDias());
            laudo.put("observacoes", ordem.getLaudoTecnico().getObservacoes());
            mapa.put("laudoTecnico", laudo);
        }

        if (ordem.getItens() != null) {
            List<Map<String, Object>> itensMapa = new ArrayList<>();
            for (OrdemServicoCanonica.ItemOrdemCanonico item : ordem.getItens()) {
                if (item != null) {
                    Map<String, Object> itemMap = new LinkedHashMap<>();
                    itemMap.put("catalogoItemId", item.getCatalogoItemIdMongo());
                    itemMap.put("catalogoItemIdSql", item.getCatalogoItemIdSql());
                    itemMap.put("codigo", item.getCodigo());
                    itemMap.put("nome", item.getNome());
                    itemMap.put("tipo", item.getTipo());
                    itemMap.put("unidadeMedida", item.getUnidadeMedida());
                    itemMap.put("quantidade", item.getQuantidade());
                    itemMap.put("valorUnitario", item.getValorUnitario());
                    itemMap.put("desconto", item.getDesconto());
                    itemMap.put("subtotal", item.getSubtotal());
                    itensMapa.add(itemMap);
                }
            }
            mapa.put("itens", itensMapa);
        }

        return objectMapper.writeValueAsString(mapa);
    }
}
