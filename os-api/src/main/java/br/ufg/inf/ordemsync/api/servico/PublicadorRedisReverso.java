package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.modelo.AprovacaoCliente;
import br.ufg.inf.ordemsync.api.modelo.OrdemServicoDocumento;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Publicador Redis Pub/Sub (Lettuce) responsavel por emitir eventos reversos de aprovacao
 * do cliente no canal {@code ordemsync:os:odm-para-orm}. Controlado pela propriedade
 * {@code ordemsync.redis.publicacao-habilitada} (desabilitada em testes unitarios offline).
 */
@Component
public class PublicadorRedisReverso implements PublicadorEventoReverso {

    private static final Logger LOGGER = LoggerFactory.getLogger(PublicadorRedisReverso.class);

    /** Canal padrao para sincronizacao reversa de ordens de servico ODM para ORM. */
    public static final String CANAL_PADRAO = "ordemsync:os:odm-para-orm";

    private final boolean publicacaoHabilitada;
    private final String uriRedis;
    private final String canalOdmParaOrm;
    private final ObjectMapper objectMapper;

    private volatile RedisClient redisClient;

    /**
     * Inicializa o publicador reverso com as configuracoes definidas em {@code application.properties}.
     *
     * @param publicacaoHabilitada flag que ativa ou desativa a publicacao efetiva no Redis
     * @param uriRedis             URI de conexao Lettuce (ex.: {@code redis://localhost:6379})
     * @param canalOdmParaOrm      nome do canal Redis Pub/Sub de destino
     */
    public PublicadorRedisReverso(
            @Value("${ordemsync.redis.publicacao-habilitada:false}") boolean publicacaoHabilitada,
            @Value("${ordemsync.redis.uri:redis://localhost:6379}") String uriRedis,
            @Value("${ordemsync.redis.canal-os-odm-para-orm:" + CANAL_PADRAO + "}") String canalOdmParaOrm) {
        this.publicacaoHabilitada = publicacaoHabilitada;
        this.uriRedis = uriRedis;
        this.canalOdmParaOrm = canalOdmParaOrm;
        this.objectMapper = JsonMapper.builder().build();
    }

    /**
     * Serializa a decisao do cliente no envelope compativel com {@code EventoCrud} (com hash
     * SHA-256 anti-loop) e publica no canal {@code ordemsync:os:odm-para-orm} quando habilitado.
     *
     * @param documento ordem de servico atualizada no MongoDB
     * @param aprovacao registro da decisao do cliente
     */
    @Override
    public void publicarAprovacaoCliente(OrdemServicoDocumento documento, AprovacaoCliente aprovacao) {
        if (!publicacaoHabilitada) {
            LOGGER.debug("Publicacao Redis reversa desabilitada; evento da OS {} ignorado.",
                    documento != null ? documento.getProtocolo() : "null");
            return;
        }
        String mensagemJson = montarEnvelopeEventoJson(documento, aprovacao);
        try {
            RedisClient cliente = obterClienteRedis();
            try (StatefulRedisConnection<String, String> conexao = cliente.connect()) {
                long assinantes = conexao.sync().publish(canalOdmParaOrm, mensagemJson);
                LOGGER.info("Evento reverso publicado em {} para OS {} (assinantes={}).",
                        canalOdmParaOrm, documento.getProtocolo(), assinantes);
            }
        } catch (RuntimeException e) {
            LOGGER.warn("Nao foi possivel publicar evento reverso no Redis ({}) para OS {}: {}",
                    canalOdmParaOrm, documento != null ? documento.getProtocolo() : "null", e.getMessage());
        }
    }

    /**
     * Monta o envelope JSON de {@code EventoCrud} contendo o payload canonico da decisao do cliente
     * e o hash SHA-256 deterministico para bloqueio anti-loop no integrador.
     *
     * @param documento ordem de servico atualizada
     * @param aprovacao decisao do cliente
     * @return texto JSON pronto para publicacao no canal Redis
     */
    public String montarEnvelopeEventoJson(OrdemServicoDocumento documento, AprovacaoCliente aprovacao) {
        Map<String, Object> payloadOrdenado = new TreeMap<>();
        payloadOrdenado.put("aprovado", aprovacao.isAprovado());
        payloadOrdenado.put("comentario", aprovacao.getComentario() != null ? aprovacao.getComentario() : "");
        payloadOrdenado.put("decididoEm",
                aprovacao.getDecididoEm() != null ? aprovacao.getDecididoEm().toString() : Instant.now().toString());
        payloadOrdenado.put("idMongo", documento.getId());
        payloadOrdenado.put("idSql", documento.getIdSql());
        payloadOrdenado.put("nomeCliente", aprovacao.getNomeCliente() != null ? aprovacao.getNomeCliente() : "");
        payloadOrdenado.put("protocolo", documento.getProtocolo());
        payloadOrdenado.put("status", documento.getStatus() != null ? documento.getStatus().name() : null);
        payloadOrdenado.put("versaoOrcamento", aprovacao.getVersaoOrcamento());

        String payloadJson = objectMapper.writeValueAsString(payloadOrdenado);
        String hashSha256 = calcularSha256(payloadJson);

        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("idEvento", UUID.randomUUID().toString());
        envelope.put("origem", "API_MONGODB");
        envelope.put("entidade", "ORDEM_SERVICO");
        envelope.put("operacao", "ATUALIZACAO");
        envelope.put("idSql", documento.getIdSql());
        envelope.put("idMongo", documento.getId());
        envelope.put("hashConteudo", hashSha256);
        envelope.put("ocorridoEm", Instant.now().toString());
        envelope.put("payloadJson", payloadJson);

        return objectMapper.writeValueAsString(envelope);
    }

    /**
     * Indica se a publicacao efetiva no barramento Redis esta habilitada na configuracao atual.
     *
     * @return {@code true} se habilitada
     */
    public boolean isPublicacaoHabilitada() {
        return publicacaoHabilitada;
    }

    /**
     * Encerra o cliente Lettuce ao finalizar o contexto Spring, se houver sido inicializado.
     */
    @PreDestroy
    public void encerrar() {
        if (redisClient != null) {
            redisClient.shutdown();
            redisClient = null;
        }
    }

    private RedisClient obterClienteRedis() {
        if (redisClient == null) {
            synchronized (this) {
                if (redisClient == null) {
                    redisClient = RedisClient.create(uriRedis);
                }
            }
        }
        return redisClient;
    }

    private String calcularSha256(String texto) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponivel na JVM", e);
        }
    }
}
