package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.redis.PublicadorEventos;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.EventoOutbox;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.StatusEnvioOutbox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do MonitorOutboxService (poller SQLite, publicacao Redis e controle de retries)")
class MonitorOutboxServiceTest {

    private Database database;
    private OutboxRepositorio outboxRepositorio;
    private MapeamentoIdRepositorio mapeamentoRepositorio;

    @BeforeEach
    void configurarBanco() {
        database = Database.abrirEmMemoria();
        database.criarTabelas(MapeamentoId.class);
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        mapeamentoRepositorio = new MapeamentoIdRepositorio(database.getConnectionSource());
    }

    @AfterEach
    void encerrarBanco() {
        database.close();
    }

    @Test
    @DisplayName("Deve ler eventos PENDENTE de ORDEM_SERVICO, publicar em ordemsync:os:orm-para-odm e marcar ENVIADO")
    void devePublicarEventosPendentesEMarcarComoEnviado() {
        mapeamentoRepositorio.registrarOuAtualizar("CLIENTE", 1, "cli-mongo-1", "h1");
        mapeamentoRepositorio.registrarOuAtualizar("ATIVO", 2, "atv-mongo-2", "h2");

        String payloadOs = """
                {
                  "id": 10,
                  "protocolo": "OS-2026-0001",
                  "status": "ABERTA",
                  "prioridade": "ALTA",
                  "titulo": "Troca de tela",
                  "problemaRelatado": "Display trincado",
                  "valorEstimado": 420.0,
                  "cliente": {"id": 1, "nome": "Ana", "documento": "111.111.111-11", "telefone": "62999990000"},
                  "ativo": {"id": 2, "categoria": "ELETRONICO", "identificadorUnico": "SN-01", "marca": "Dell", "modelo": "XPS"}
                }
                """;
        EventoOutbox evento = outboxRepositorio.registrar("ORDEM_SERVICO", 10, OperacaoOutbox.CRIACAO, payloadOs);

        List<String> canaisPublicados = new ArrayList<>();
        List<String> mensagensPublicadas = new ArrayList<>();
        PublicadorEventos publicadorSimulado = (canal, mensagem) -> {
            canaisPublicados.add(canal);
            mensagensPublicadas.add(mensagem);
        };

        try (MonitorOutboxService monitor = new MonitorOutboxService(
                outboxRepositorio, mapeamentoRepositorio, publicadorSimulado)) {
            int publicados = monitor.processarCicloPendentes();
            assertEquals(1, publicados);
        }

        assertEquals(1, canaisPublicados.size());
        assertEquals(CanaisRedis.CANAL_OS_ORM_PARA_ODM, canaisPublicados.get(0));

        EventoCrud publicado = EventoCrud.deJson(mensagensPublicadas.get(0));
        assertEquals(EventoCrud.ORIGEM_DESKTOP, publicado.getOrigem());
        assertEquals("ORDEM_SERVICO", publicado.getEntidade());
        assertEquals(10, publicado.getIdSql());
        assertTrue(publicado.getPayloadJson().contains("cli-mongo-1"));
        assertTrue(publicado.getPayloadJson().contains("atv-mongo-2"));

        EventoOutbox atualizado = outboxRepositorio.buscarPorId(evento.getId()).orElseThrow();
        assertEquals(StatusEnvioOutbox.ENVIADO, atualizado.getStatusEnvio());
        assertEquals(0, atualizado.getTentativas());
    }

    @Test
    @DisplayName("Deve incrementar tentativas em caso de falha no Redis e marcar como ERRO ao atingir o limite de retries")
    void deveControlarRetriesEMarcarComoErroAoAtingirLimite() {
        String payloadOs = """
                {
                  "id": 11,
                  "protocolo": "OS-2026-0002",
                  "status": "ABERTA",
                  "prioridade": "NORMAL",
                  "titulo": "Manutencao preventiva",
                  "problemaRelatado": "Limpeza interna",
                  "valorEstimado": 150.0
                }
                """;
        EventoOutbox evento = outboxRepositorio.registrar("ORDEM_SERVICO", 11, OperacaoOutbox.CRIACAO, payloadOs);
        PublicadorEventos publicadorComFalha = (canal, mensagem) -> {
            throw new IllegalStateException("Redis indisponivel");
        };

        try (MonitorOutboxService monitor = new MonitorOutboxService(
                outboxRepositorio, mapeamentoRepositorio, publicadorComFalha, 3)) {
            assertEquals(0, monitor.processarCicloPendentes());
            EventoOutbox apos1 = outboxRepositorio.buscarPorId(evento.getId()).orElseThrow();
            assertEquals(1, apos1.getTentativas());
            assertEquals(StatusEnvioOutbox.PENDENTE, apos1.getStatusEnvio());

            assertEquals(0, monitor.processarCicloPendentes());
            EventoOutbox apos2 = outboxRepositorio.buscarPorId(evento.getId()).orElseThrow();
            assertEquals(2, apos2.getTentativas());
            assertEquals(StatusEnvioOutbox.PENDENTE, apos2.getStatusEnvio());

            assertEquals(0, monitor.processarCicloPendentes());
            EventoOutbox apos3 = outboxRepositorio.buscarPorId(evento.getId()).orElseThrow();
            assertEquals(3, apos3.getTentativas());
            assertEquals(StatusEnvioOutbox.ERRO, apos3.getStatusEnvio());

            assertTrue(outboxRepositorio.listarPendentes().isEmpty());
        }
    }
}
