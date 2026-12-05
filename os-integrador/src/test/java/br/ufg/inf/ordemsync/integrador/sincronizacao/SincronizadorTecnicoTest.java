package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.TecnicoCanonico;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.Tecnico;
import br.ufg.inf.ordemsync.orm.TecnicoRepositorio;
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

@DisplayName("Testes de sincronizacao bidirecional de tecnicos e bloqueio anti-loop SHA-256")
class SincronizadorTecnicoTest {

    private Database database;
    private TecnicoRepositorio tecnicoRepositorio;
    private OutboxRepositorio outboxRepositorio;
    private MapeamentoIdRepositorio mapeamentoRepositorio;
    private List<String> mensagensPublicadas;
    private AtomicInteger chamadasCriarApi;
    private SincronizadorTecnico sincronizador;

    @BeforeEach
    void inicializar() {
        database = Database.abrirEmMemoria();
        database.criarTabelas(MapeamentoId.class);

        tecnicoRepositorio = new TecnicoRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        mapeamentoRepositorio = new MapeamentoIdRepositorio(database.getConnectionSource());

        mensagensPublicadas = new ArrayList<>();
        chamadasCriarApi = new AtomicInteger(0);

        DestinoApiTecnico destinoSimulado = new DestinoApiTecnico() {
            @Override
            public String criar(TecnicoCanonico tecnico) {
                chamadasCriarApi.incrementAndGet();
                return "tec-mongo-" + tecnico.getIdSql();
            }

            @Override
            public String atualizar(String idMongo, TecnicoCanonico tecnico) {
                return idMongo;
            }

            @Override
            public void remover(String idMongo) {
            }
        };

        sincronizador = new SincronizadorTecnico(
                tecnicoRepositorio,
                outboxRepositorio,
                mapeamentoRepositorio,
                (canal, mensagem) -> {
                    assertEquals(CanaisRedis.CANAL_TECNICOS, canal);
                    mensagensPublicadas.add(mensagem);
                },
                destinoSimulado,
                new AntiLoopHashService());
    }

    @AfterEach
    void encerrar() {
        database.close();
    }

    @Test
    @DisplayName("Deve drenar outbox de tecnicos, propagar para a API e bloquear ecos repetidos")
    void deveSincronizarTecnicoParaApiEBloquearEco() throws Exception {
        Tecnico tecnico = tecnicoRepositorio.criar(
                new Tecnico("Carla Nogueira", "Eletronica Industrial", "CREA-GO-7788", true));
        outboxRepositorio.registrar(
                SincronizadorTecnico.ENTIDADE_TECNICO,
                tecnico.getId(),
                OperacaoOutbox.CRIACAO,
                new ObjectMapper().writeValueAsString(tecnico));

        assertEquals(1, sincronizador.processarOutboxPendentes());
        assertEquals(1, mensagensPublicadas.size());

        String mensagem = mensagensPublicadas.get(0);
        assertTrue(sincronizador.processarMensagemRecebida(mensagem));
        assertEquals(1, chamadasCriarApi.get());

        assertFalse(sincronizador.processarMensagemRecebida(mensagem));
        assertEquals(1, chamadasCriarApi.get());
    }

    @Test
    @DisplayName("Deve sincronizar tecnico originado da API para o SQLite sem gerar loop no outbox")
    void deveSincronizarTecnicoDaApiParaSqlite() {
        TecnicoCanonico canonico = new TecnicoCanonico(
                null, "tec-mongo-55", "Thiago Souza", "Mecanica Diesel", "CFT-GO-8855", true, null);
        String hash = canonico.calcularHashSha256();

        EventoCrud eventoApi = EventoCrud.criar(
                EventoCrud.ORIGEM_API,
                SincronizadorTecnico.ENTIDADE_TECNICO,
                OperacaoOutbox.CRIACAO.name(),
                null,
                "tec-mongo-55",
                hash,
                canonico.paraJson());

        assertTrue(sincronizador.processarMensagemRecebida(eventoApi.paraJson()));
        Optional<Tecnico> salvo = tecnicoRepositorio.buscarPorRegistroProfissional("CFT-GO-8855");
        assertTrue(salvo.isPresent());
        assertEquals("Thiago Souza", salvo.get().getNome());
        assertEquals(0, outboxRepositorio.listarPendentes().size());

        assertFalse(sincronizador.processarMensagemRecebida(eventoApi.paraJson()));
    }
}
