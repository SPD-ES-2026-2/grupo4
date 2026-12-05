package br.ufg.inf.ordemsync.orm;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes de persistencia para tabela EventoOutbox")
class OutboxRepositorioTest {

    private Database database;
    private OutboxRepositorio outboxRepositorio;

    @BeforeEach
    void configurarBanco() {
        database = Database.abrirEmMemoria();
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
    }

    @AfterEach
    void fecharBanco() {
        if (database != null) {
            database.close();
        }
    }

    @Test
    @DisplayName("Deve registrar eventos pendentes, marcar envio e controlar falhas")
    void deveControlarCicloDeVidaDosEventosOutbox() {
        EventoOutbox primeiro = outboxRepositorio.registrar(
                "CLIENTE", 1, OperacaoOutbox.CRIACAO, "{\"id\":1,\"nome\":\"Ana\"}");
        EventoOutbox segundo = outboxRepositorio.registrar(
                "CLIENTE", 1, OperacaoOutbox.ATUALIZACAO, "{\"id\":1,\"nome\":\"Ana Clara\"}");

        assertNotNull(primeiro.getId());
        assertEquals(StatusEnvioOutbox.PENDENTE, primeiro.getStatusEnvio());
        assertEquals(0, primeiro.getTentativas());

        List<EventoOutbox> pendentes = outboxRepositorio.listarPendentes();
        assertEquals(2, pendentes.size());
        assertEquals(primeiro.getId(), pendentes.get(0).getId());
        assertEquals(segundo.getId(), pendentes.get(1).getId());

        outboxRepositorio.marcarComoEnviado(primeiro.getId());
        assertEquals(StatusEnvioOutbox.ENVIADO,
                outboxRepositorio.buscarPorId(primeiro.getId()).orElseThrow().getStatusEnvio());
        assertEquals(1, outboxRepositorio.listarPendentes().size());

        EventoOutbox aposPrimeiraFalha = outboxRepositorio.registrarFalhaEnvio(segundo.getId(), 2);
        assertEquals(1, aposPrimeiraFalha.getTentativas());
        assertEquals(StatusEnvioOutbox.PENDENTE, aposPrimeiraFalha.getStatusEnvio());

        EventoOutbox aposSegundaFalha = outboxRepositorio.registrarFalhaEnvio(segundo.getId(), 2);
        assertEquals(2, aposSegundaFalha.getTentativas());
        assertEquals(StatusEnvioOutbox.ERRO, aposSegundaFalha.getStatusEnvio());
        assertTrue(outboxRepositorio.listarPendentes().isEmpty());
    }
}
