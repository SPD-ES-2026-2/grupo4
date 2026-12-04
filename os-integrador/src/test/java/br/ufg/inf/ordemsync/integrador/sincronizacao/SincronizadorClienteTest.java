package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.ClienteCanonico;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do SincronizadorCliente (Outbox, Pub/Sub e prevencao de loop)")
class SincronizadorClienteTest {

    private Database database;
    private ClienteRepositorio clienteRepositorio;
    private OutboxRepositorio outboxRepositorio;
    private MapeamentoIdRepositorio mapeamentoRepositorio;
    private ObjectMapper objectMapper;

    @BeforeEach
    void preparar() {
        database = Database.abrirEmMemoria();
        database.criarTabelas(MapeamentoId.class);
        clienteRepositorio = new ClienteRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        mapeamentoRepositorio = new MapeamentoIdRepositorio(database.getConnectionSource());
        objectMapper = new ObjectMapper();
    }

    @AfterEach
    void encerrar() {
        if (database != null) {
            database.close();
        }
    }

    @Test
    @DisplayName("Deve publicar evento do outbox em ordemsync:clientes, propagar para API e ignorar replay de mesmo hash")
    void deveSincronizarDesktopParaApiEEvitarLoop() throws Exception {
        Cliente cliente = clienteRepositorio.criar(new Cliente(
                "Gabriel Santos", "333.444.555-66", "(62) 99123-4567", "gabriel@exemplo.com", "Setor Coimbra"));
        outboxRepositorio.registrar(
                "CLIENTE", cliente.getId(), OperacaoOutbox.CRIACAO, objectMapper.writeValueAsString(cliente));

        List<String> mensagensPublicadas = new ArrayList<>();
        AtomicInteger chamadasCriarApi = new AtomicInteger();

        DestinoApiCliente destinoSimulado = new DestinoApiCliente() {
            @Override
            public String criar(ClienteCanonico c) {
                chamadasCriarApi.incrementAndGet();
                return "mongo-id-100";
            }

            @Override
            public String atualizar(String idMongo, ClienteCanonico c) {
                return idMongo;
            }

            @Override
            public void remover(String idMongo) {
            }
        };

        SincronizadorCliente sincronizador = new SincronizadorCliente(
                clienteRepositorio,
                outboxRepositorio,
                mapeamentoRepositorio,
                (canal, msg) -> {
                    assertEquals(CanaisRedis.CANAL_CLIENTES, canal);
                    mensagensPublicadas.add(msg);
                },
                destinoSimulado);

        int publicados = sincronizador.processarOutboxPendentes();
        assertEquals(1, publicados);
        assertTrue(outboxRepositorio.listarPendentes().isEmpty());
        assertEquals(1, mensagensPublicadas.size());

        boolean primeiraAplicacao = sincronizador.processarMensagemRecebida(mensagensPublicadas.get(0));
        boolean segundaAplicacaoRepetida = sincronizador.processarMensagemRecebida(mensagensPublicadas.get(0));

        assertTrue(primeiraAplicacao);
        assertFalse(segundaAplicacaoRepetida);
        assertEquals(1, chamadasCriarApi.get());

        MapeamentoId mapa = mapeamentoRepositorio.buscarPorEntidadeEIdSql("CLIENTE", cliente.getId()).orElseThrow();
        assertEquals("mongo-id-100", mapa.getIdMongo());
    }

    @Test
    @DisplayName("Deve aplicar cliente originado na API MongoDB no SQLite local sem gravar novo EventoOutbox")
    void deveSincronizarApiParaSqliteSemGerarOutbox() {
        SincronizadorCliente sincronizador = new SincronizadorCliente(
                clienteRepositorio, outboxRepositorio, mapeamentoRepositorio, (canal, msg) -> { }, null);

        ClienteCanonico canonico = new ClienteCanonico(
                null, "mongo-id-999", "Renata Alves", "999.888.777-66",
                "(62) 98765-4321", "renata@exemplo.com", "Setor Nova Suica", "2026-12-03T10:00:00Z");

        EventoCrud eventoApi = EventoCrud.criar(
                EventoCrud.ORIGEM_API,
                "CLIENTE",
                "CRIACAO",
                null,
                "mongo-id-999",
                canonico.calcularHashSha256(),
                canonico.paraJson());

        boolean aplicado = sincronizador.processarMensagemRecebida(eventoApi.paraJson());
        boolean repetido = sincronizador.processarMensagemRecebida(eventoApi.paraJson());

        assertTrue(aplicado);
        assertFalse(repetido);
        assertEquals(1L, clienteRepositorio.contar());
        assertTrue(outboxRepositorio.listarPendentes().isEmpty());

        Cliente salvoSql = clienteRepositorio.buscarPorDocumento("999.888.777-66").orElseThrow();
        assertEquals("Renata Alves", salvoSql.getNome());
        MapeamentoId mapa = mapeamentoRepositorio.buscarPorEntidadeEIdMongo("CLIENTE", "mongo-id-999").orElseThrow();
        assertEquals(salvoSql.getId(), mapa.getIdSql());
    }
}
