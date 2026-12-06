package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.modelo.AprovacaoCliente;
import br.ufg.inf.ordemsync.api.modelo.OrdemServicoDocumento;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do PublicadorRedisReverso (flag desabilitada e envelope SHA-256)")
class PublicadorRedisReversoTest {

    @Test
    @DisplayName("Nao deve conectar ao Redis quando ordemsync.redis.publicacao-habilitada for false e deve gerar envelope valido")
    void deveRespeitarFlagDesabilitadaEMontarEnvelopeComHashSha256() {
        PublicadorRedisReverso publicador = new PublicadorRedisReverso(
                false, "redis://localhost:6399", PublicadorRedisReverso.CANAL_PADRAO);
        assertFalse(publicador.isPublicacaoHabilitada());

        OrdemServicoDocumento doc = new OrdemServicoDocumento();
        doc.setId("mongo-os-10");
        doc.setIdSql(10);
        doc.setProtocolo("OS-2026-0010");
        doc.setStatus(StatusOrdemServico.EM_EXECUCAO);

        AprovacaoCliente aprovacao = new AprovacaoCliente(
                true, "Pode iniciar o reparo.", "Lucas Alves", 2, Instant.parse("2026-12-03T15:00:00Z"));

        assertDoesNotThrow(() -> publicador.publicarAprovacaoCliente(doc, aprovacao));

        String json = publicador.montarEnvelopeEventoJson(doc, aprovacao);
        assertTrue(json.contains("\"origem\":\"API_MONGODB\""));
        assertTrue(json.contains("\"entidade\":\"ORDEM_SERVICO\""));
        assertTrue(json.contains("\"idMongo\":\"mongo-os-10\""));
        assertTrue(json.contains("\"idSql\":10"));
        assertTrue(json.contains("\"hashConteudo\":"));
        assertTrue(json.contains("Pode iniciar o reparo."));
    }
}
