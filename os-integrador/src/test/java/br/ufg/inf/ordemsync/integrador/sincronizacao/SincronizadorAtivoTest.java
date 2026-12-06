package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.AtivoCanonico;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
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
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes de sincronizacao bidirecional de ativos e bloqueio anti-loop SHA-256")
class SincronizadorAtivoTest {

    private Database database;
    private ClienteRepositorio clienteRepositorio;
    private AtivoRepositorio ativoRepositorio;
    private OutboxRepositorio outboxRepositorio;
    private MapeamentoIdRepositorio mapeamentoRepositorio;
    private AntiLoopHashService antiLoopService;
    private List<String> mensagensPublicadas;
    private AtomicInteger chamadasCriarApi;
    private SincronizadorAtivo sincronizador;
    private Cliente clienteSql;

    @BeforeEach
    void inicializar() {
        database = Database.abrirEmMemoria();
        database.criarTabelas(MapeamentoId.class);

        clienteRepositorio = new ClienteRepositorio(database.getConnectionSource());
        ativoRepositorio = new AtivoRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        mapeamentoRepositorio = new MapeamentoIdRepositorio(database.getConnectionSource());
        antiLoopService = new AntiLoopHashService();

        clienteSql = clienteRepositorio.criar(
                new Cliente("Empresa Beta", "44.555.666/0001-77", "(62) 3222-0000", "beta@exemplo.com", "Goiania"));
        mapeamentoRepositorio.registrarOuAtualizar(
                SincronizadorCliente.ENTIDADE_CLIENTE, clienteSql.getId(), "cli-mongo-1", "hash-cli-1");

        mensagensPublicadas = new ArrayList<>();
        chamadasCriarApi = new AtomicInteger(0);

        DestinoApiAtivo destinoSimulado = new DestinoApiAtivo() {
            @Override
            public String criar(AtivoCanonico ativo) {
                chamadasCriarApi.incrementAndGet();
                return "ativo-mongo-" + ativo.getIdSql();
            }

            @Override
            public String atualizar(String idMongo, AtivoCanonico ativo) {
                return idMongo;
            }

            @Override
            public void remover(String idMongo) {
            }
        };

        sincronizador = new SincronizadorAtivo(
                ativoRepositorio,
                clienteRepositorio,
                outboxRepositorio,
                mapeamentoRepositorio,
                (canal, mensagem) -> {
                    assertEquals(CanaisRedis.CANAL_ATIVOS, canal);
                    mensagensPublicadas.add(mensagem);
                },
                destinoSimulado,
                antiLoopService);
    }

    @AfterEach
    void encerrar() {
        database.close();
    }

    @Test
    @DisplayName("Deve publicar ativo do outbox, enviar para a API e bloquear eco com mesmo hash SHA-256")
    void deveSincronizarAtivoParaApiEBloquearEco() throws Exception {
        Ativo ativo = ativoRepositorio.criar(new Ativo(
                clienteSql, CategoriaAtivo.PREDIAL_CLIMATIZACAO, "PAT-AC-500",
                "Daikin", "Inverter 24k", "Sala servidores"));
        String payloadOutbox = new ObjectMapper().writeValueAsString(ativo);
        outboxRepositorio.registrar(
                SincronizadorAtivo.ENTIDADE_ATIVO, ativo.getId(), OperacaoOutbox.CRIACAO, payloadOutbox);

        int publicados = sincronizador.processarOutboxPendentes();
        assertEquals(1, publicados);
        assertEquals(1, mensagensPublicadas.size());

        String mensagemRedis = mensagensPublicadas.get(0);
        assertTrue(sincronizador.processarMensagemRecebida(mensagemRedis));
        assertEquals(1, chamadasCriarApi.get());

        // Reenvio identico (eco) deve ser bloqueado pelo AntiLoopHashService
        assertFalse(sincronizador.processarMensagemRecebida(mensagemRedis));
        assertEquals(1, chamadasCriarApi.get());

        // Simula retorno pela API com o mesmo conteudo (mesmo hash) -> tambem deve ser bloqueado
        EventoCrud original = EventoCrud.deJson(mensagemRedis);
        EventoCrud ecoDaApi = EventoCrud.criar(
                EventoCrud.ORIGEM_API,
                SincronizadorAtivo.ENTIDADE_ATIVO,
                OperacaoOutbox.ATUALIZACAO.name(),
                ativo.getId(),
                "ativo-mongo-" + ativo.getId(),
                original.getHashConteudo(),
                original.getPayloadJson());
        assertFalse(sincronizador.processarMensagemRecebida(ecoDaApi.paraJson()));
    }

    @Test
    @DisplayName("Deve sincronizar ativo criado na API (MongoDB) para o SQLite resolvendo cliente 1:N")
    void deveSincronizarAtivoDaApiParaSqlite() {
        AtivoCanonico canonico = new AtivoCanonico(
                null, "ativo-mongo-99", null, "cli-mongo-1",
                "VEICULO", "PLACA-9988", "Fiat", "Fiorino", "Frota entregas", null);
        String hash = canonico.calcularHashSha256();

        EventoCrud eventoApi = EventoCrud.criar(
                EventoCrud.ORIGEM_API,
                SincronizadorAtivo.ENTIDADE_ATIVO,
                OperacaoOutbox.CRIACAO.name(),
                null,
                "ativo-mongo-99",
                hash,
                canonico.paraJson());

        assertTrue(sincronizador.processarMensagemRecebida(eventoApi.paraJson()));

        Optional<Ativo> salvoSql = ativoRepositorio.buscarPorIdentificadorUnico("PLACA-9988");
        assertTrue(salvoSql.isPresent());
        assertEquals(clienteSql.getId(), salvoSql.get().getCliente().getId());
        assertEquals(CategoriaAtivo.VEICULO, salvoSql.get().getCategoria());
        assertEquals(0, outboxRepositorio.listarPendentes().size());

        // Segundo recebimento identico deve ser bloqueado
        assertFalse(sincronizador.processarMensagemRecebida(eventoApi.paraJson()));
    }
}
