package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Servico centralizado de protecao anti-loop para sincronizacao bidirecional via Redis Pub/Sub.
 * Calcula hashes SHA-256 deterministicos sobre payloads canonicos normalizados e bloqueia
 * eventos de eco (mesmo hash ja aplicado) ou eventos que retornam a propria origem produtora.
 */
public class AntiLoopHashService {

    private final ObjectMapper mapperCanonico;
    private final Map<String, String> ultimosHashesEmMemoria;

    /**
     * Inicializa o servico anti-loop com serializador JSON deterministico e cache concorrente em memoria.
     */
    public AntiLoopHashService() {
        this.mapperCanonico = new ObjectMapper();
        this.mapperCanonico.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
        this.ultimosHashesEmMemoria = new ConcurrentHashMap<>();
    }

    /**
     * Gera o resumo SHA-256 hexadecimal minusculo de um payload JSON canonico.
     * Quando o texto informado for um JSON valido, suas chaves sao ordenadas recursivamente
     * antes do calculo para garantir determinismo independente da ordem de serializacao.
     *
     * @param payloadCanonico texto JSON ou representacao textual canonica do payload
     * @return hash SHA-256 com 64 caracteres hexadecimais minusculos
     */
    public String calcularHashSha256(String payloadCanonico) {
        String entrada = payloadCanonico == null ? "" : payloadCanonico.trim();
        String normalizado = normalizarJsonCanonico(entrada);
        return aplicarSha256(normalizado);
    }

    /**
     * Gera o resumo SHA-256 deterministico a partir de uma sequencia ordenada de campos de negocio.
     *
     * @param campos valores textuais dos atributos de negocio
     * @return hash SHA-256 com 64 caracteres hexadecimais minusculos
     */
    public String calcularHashCampos(String... campos) {
        StringBuilder construtor = new StringBuilder();
        if (campos != null) {
            for (int i = 0; i < campos.length; i++) {
                if (i > 0) {
                    construtor.append('|');
                }
                String valor = campos[i];
                construtor.append(valor == null ? "" : valor.trim());
            }
        }
        return aplicarSha256(construtor.toString());
    }

    /**
     * Verifica se o evento esta retornando para o mesmo ambiente que o originou.
     *
     * @param evento        envelope do evento recebido via Redis
     * @param origemDestino identificador do ambiente de destino ({@link EventoCrud#ORIGEM_DESKTOP}
     *                      ou {@link EventoCrud#ORIGEM_API})
     * @return {@code true} se o evento originou-se no proprio destino e deve ser descartado
     */
    public boolean ehRetornoParaPropriaOrigem(EventoCrud evento, String origemDestino) {
        if (evento == null || evento.getOrigem() == null || origemDestino == null) {
            return false;
        }
        return origemDestino.equalsIgnoreCase(evento.getOrigem().trim());
    }

    /**
     * Verifica se o hash recebido coincide com o ultimo hash ja sincronizado para o registro.
     *
     * @param hashAtual            hash SHA-256 do evento atual
     * @param ultimoHashPersistido hash armazenado em {@link MapeamentoId}
     * @return {@code true} quando ambos sao nao nulos e identicos
     */
    public boolean ehEcoMesmoHash(String hashAtual, String ultimoHashPersistido) {
        if (hashAtual == null || hashAtual.isBlank() || ultimoHashPersistido == null) {
            return false;
        }
        return hashAtual.equals(ultimoHashPersistido);
    }

    /**
     * Avalia de forma unificada se um evento recebido do barramento Redis deve ser bloqueado.
     * Bloqueia quando ocorre retorno a propria origem, quando o hash coincide com o
     * {@code ultimoHash} persistido em {@link MapeamentoId} ou quando o mesmo hash ja foi
     * processado recentemente para a mesma chave logica em memoria.
     *
     * @param evento        envelope {@link EventoCrud} recebido
     * @param origemDestino ambiente que esta prestes a aplicar o evento
     * @param mapeamento    registro de correlacao existente em {@code mapeamento_ids}, se houver
     * @param hashAtual     hash SHA-256 calculado ou transportado no evento
     * @return {@code true} se o evento e um eco/loop e deve ser bloqueado; {@code false} se pode prosseguir
     */
    public boolean deveBloquearEvento(
            EventoCrud evento,
            String origemDestino,
            Optional<MapeamentoId> mapeamento,
            String hashAtual) {
        if (evento == null || evento.getOrigem() == null || evento.getOrigem().isBlank()) {
            return true;
        }
        if (ehRetornoParaPropriaOrigem(evento, origemDestino)) {
            return true;
        }

        boolean ehExclusao = OperacaoOutbox.EXCLUSAO.name().equalsIgnoreCase(evento.getOperacao());
        String hashEfetivo = ehExclusao ? "EXCLUIDO:" + hashAtual : hashAtual;

        if (mapeamento != null && mapeamento.isPresent()) {
            MapeamentoId registro = mapeamento.get();
            if (ehEcoMesmoHash(hashEfetivo, registro.getUltimoHash())) {
                return true;
            }
            if (!ehExclusao
                    && EventoCrud.ORIGEM_API.equalsIgnoreCase(origemDestino)
                    && registro.getIdMongo() != null
                    && ehEcoMesmoHash(hashAtual, registro.getUltimoHash())) {
                return true;
            }
        }

        String chaveMemoria = construirChaveMemoria(evento, origemDestino);
        if (chaveMemoria != null) {
            String ultimoMemoria = ultimosHashesEmMemoria.get(chaveMemoria);
            if (ehEcoMesmoHash(hashEfetivo, ultimoMemoria)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Registra o hash efetivo de um evento aplicado com sucesso para impedir reprocessamento
     * de ecos imediatos no mesmo processo integrador.
     *
     * @param evento        envelope aplicado
     * @param origemDestino ambiente onde a alteracao foi gravada
     * @param hashAtual     hash SHA-256 do conteudo sincronizado
     */
    public void registrarProcessamento(EventoCrud evento, String origemDestino, String hashAtual) {
        if (evento == null || hashAtual == null || hashAtual.isBlank()) {
            return;
        }
        String chaveMemoria = construirChaveMemoria(evento, origemDestino);
        if (chaveMemoria != null) {
            boolean ehExclusao = OperacaoOutbox.EXCLUSAO.name().equalsIgnoreCase(evento.getOperacao());
            String hashEfetivo = ehExclusao ? "EXCLUIDO:" + hashAtual : hashAtual;
            ultimosHashesEmMemoria.put(chaveMemoria, hashEfetivo);
        }
    }

    /**
     * Limpa o historico de hashes mantido em memoria (util em testes automatizados).
     */
    public void limparHistoricoMemoria() {
        ultimosHashesEmMemoria.clear();
    }

    private String construirChaveMemoria(EventoCrud evento, String origemDestino) {
        String idRef = evento.getIdSql() != null
                ? "SQL:" + evento.getIdSql()
                : (evento.getIdMongo() != null ? "MONGO:" + evento.getIdMongo() : null);
        if (idRef == null || evento.getEntidade() == null) {
            return null;
        }
        return evento.getEntidade().toUpperCase() + "|" + origemDestino + "|" + idRef;
    }

    private String normalizarJsonCanonico(String entrada) {
        if (entrada.isEmpty() || !(entrada.startsWith("{") || entrada.startsWith("["))) {
            return entrada;
        }
        try {
            JsonNode raiz = mapperCanonico.readTree(entrada);
            JsonNode ordenada = ordenarNos(raiz);
            return mapperCanonico.writeValueAsString(ordenada);
        } catch (JsonProcessingException e) {
            return entrada;
        }
    }

    private JsonNode ordenarNos(JsonNode no) {
        if (no.isObject()) {
            ObjectNode objetoOrdenado = mapperCanonico.createObjectNode();
            TreeMap<String, JsonNode> camposOrdenados = new TreeMap<>();
            no.fields().forEachRemaining(entry -> camposOrdenados.put(entry.getKey(), ordenarNos(entry.getValue())));
            for (Map.Entry<String, JsonNode> entry : camposOrdenados.entrySet()) {
                objetoOrdenado.set(entry.getKey(), entry.getValue());
            }
            return objetoOrdenado;
        }
        if (no.isArray()) {
            ArrayNode listaOrdenada = mapperCanonico.createArrayNode();
            for (JsonNode item : no) {
                listaOrdenada.add(ordenarNos(item));
            }
            return listaOrdenada;
        }
        return no;
    }

    private String aplicarSha256(String texto) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponivel na JVM", e);
        }
    }
}
