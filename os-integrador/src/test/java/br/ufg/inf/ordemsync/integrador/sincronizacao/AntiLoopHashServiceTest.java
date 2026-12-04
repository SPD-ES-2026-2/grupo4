package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do servico anti-loop SHA-256 AntiLoopHashService")
class AntiLoopHashServiceTest {

    private AntiLoopHashService service;

    @BeforeEach
    void configurar() {
        service = new AntiLoopHashService();
    }

    @Test
    @DisplayName("Deve gerar hash SHA-256 identico para payloads JSON semanticamente iguais com chaves fora de ordem")
    void deveGerarHashCanonicoDeterministicoParaJson() {
        String jsonA = "{\"marca\":\"Dell\",\"modelo\":\"Latitude 5440\",\"identificadorUnico\":\"SN-100\"}";
        String jsonB = "{\"identificadorUnico\":\"SN-100\", \"modelo\":\"Latitude 5440\", \"marca\":\"Dell\"}";
        String jsonAlterado = "{\"identificadorUnico\":\"SN-100\",\"modelo\":\"Latitude 7440\",\"marca\":\"Dell\"}";

        String hashA = service.calcularHashSha256(jsonA);
        String hashB = service.calcularHashSha256(jsonB);
        String hashAlterado = service.calcularHashSha256(jsonAlterado);

        assertEquals(64, hashA.length());
        assertEquals(hashA, hashB);
        assertNotEquals(hashA, hashAlterado);
    }

    @Test
    @DisplayName("Deve bloquear evento que tenta retornar para a propria origem produtora")
    void deveBloquearRetornoParaPropriaOrigem() {
        String payload = "{\"nome\":\"Rafael\",\"registroProfissional\":\"CFT-01\"}";
        String hash = service.calcularHashSha256(payload);

        EventoCrud eventoDesktop = EventoCrud.criar(
                EventoCrud.ORIGEM_DESKTOP, "TECNICO", "CRIACAO", 1, null, hash, payload);
        EventoCrud eventoApi = EventoCrud.criar(
                EventoCrud.ORIGEM_API, "TECNICO", "CRIACAO", null, "mongo-1", hash, payload);

        assertTrue(service.ehRetornoParaPropriaOrigem(eventoDesktop, EventoCrud.ORIGEM_DESKTOP));
        assertTrue(service.deveBloquearEvento(eventoDesktop, EventoCrud.ORIGEM_DESKTOP, Optional.empty(), hash));

        assertTrue(service.ehRetornoParaPropriaOrigem(eventoApi, EventoCrud.ORIGEM_API));
        assertTrue(service.deveBloquearEvento(eventoApi, EventoCrud.ORIGEM_API, Optional.empty(), hash));

        assertFalse(service.deveBloquearEvento(eventoDesktop, EventoCrud.ORIGEM_API, Optional.empty(), hash));
        assertFalse(service.deveBloquearEvento(eventoApi, EventoCrud.ORIGEM_DESKTOP, Optional.empty(), hash));
    }

    @Test
    @DisplayName("Deve bloquear evento de eco com mesmo hash SHA-256 persistido em MapeamentoId")
    void deveBloquearEcoComMesmoHashPersistido() {
        String payload = "{\"identificadorUnico\":\"ABC1D23\",\"marca\":\"Toyota\",\"modelo\":\"Corolla\"}";
        String hash = service.calcularHashSha256(payload);

        MapeamentoId mapeamento = new MapeamentoId("ATIVO", 7, "mongo-ativo-7", hash);
        EventoCrud eventoEco = EventoCrud.criar(
                EventoCrud.ORIGEM_API, "ATIVO", "ATUALIZACAO", 7, "mongo-ativo-7", hash, payload);

        assertTrue(service.deveBloquearEvento(eventoEco, EventoCrud.ORIGEM_DESKTOP, Optional.of(mapeamento), hash));

        String novoHash = service.calcularHashSha256(
                "{\"identificadorUnico\":\"ABC1D23\",\"marca\":\"Toyota\",\"modelo\":\"Corolla Altis\"}");
        assertFalse(service.deveBloquearEvento(
                eventoEco, EventoCrud.ORIGEM_DESKTOP, Optional.of(mapeamento), novoHash));
    }

    @Test
    @DisplayName("Deve bloquear reenvio consecutivo com mesmo hash registrado em memoria e permitir novo hash")
    void deveBloquearEcoRegistradoEmMemoria() {
        String payload = "{\"identificadorUnico\":\"SN-99\",\"modelo\":\"ThinkPad\"}";
        String hash = service.calcularHashSha256(payload);
        EventoCrud evento = EventoCrud.criar(
                EventoCrud.ORIGEM_DESKTOP, "ATIVO", "CRIACAO", 12, null, hash, payload);

        assertFalse(service.deveBloquearEvento(evento, EventoCrud.ORIGEM_API, Optional.empty(), hash));

        service.registrarProcessamento(evento, EventoCrud.ORIGEM_API, hash);
        assertTrue(service.deveBloquearEvento(evento, EventoCrud.ORIGEM_API, Optional.empty(), hash));

        String hashDiferente = service.calcularHashSha256("{\"identificadorUnico\":\"SN-99\",\"modelo\":\"ThinkPad X1\"}");
        assertFalse(service.deveBloquearEvento(evento, EventoCrud.ORIGEM_API, Optional.empty(), hashDiferente));
    }
}
