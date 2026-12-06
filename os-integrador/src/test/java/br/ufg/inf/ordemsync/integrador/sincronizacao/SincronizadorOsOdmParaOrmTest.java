package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.integrador.sincronizacao.DestinoTelemetriaSincronizacao.RegistroTelemetria;
import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.OrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.PrioridadeOS;
import br.ufg.inf.ordemsync.orm.StatusOrdemServico;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do SincronizadorOsOdmParaOrm (sync reverso ODM -> ORM, anti-loop SHA-256 e telemetria)")
class SincronizadorOsOdmParaOrmTest {

    private Database database;
    private OrdemServicoRepositorio ordemRepositorio;
    private OutboxRepositorio outboxRepositorio;
    private MapeamentoIdRepositorio mapeamentoRepositorio;
    private AntiLoopHashService antiLoopService;
    private List<RegistroTelemetria> telemetriasRegistradas;
    private SincronizadorOsOdmParaOrm sincronizador;
    private Cliente cliente;
    private Ativo ativo;

    @BeforeEach
    void configurarAmbiente() {
        database = Database.abrirEmMemoria();
        database.criarTabelas(MapeamentoId.class);

        ClienteRepositorio clienteRepo = new ClienteRepositorio(database.getConnectionSource());
        AtivoRepositorio ativoRepo = new AtivoRepositorio(database.getConnectionSource());
        ordemRepositorio = new OrdemServicoRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        mapeamentoRepositorio = new MapeamentoIdRepositorio(database.getConnectionSource());
        antiLoopService = new AntiLoopHashService();
        telemetriasRegistradas = new ArrayList<>();

        sincronizador = new SincronizadorOsOdmParaOrm(
                ordemRepositorio,
                mapeamentoRepositorio,
                antiLoopService,
                telemetriasRegistradas::add);

        cliente = clienteRepo.criar(new Cliente(
                "Patricia Gomes", "444.555.666-77", "(62) 98765-4321", "patricia@exemplo.com", "Setor Oeste"));
        ativo = ativoRepo.criar(new Ativo(
                cliente, CategoriaAtivo.ELETRONICO, "SN-MAC-01", "Apple", "MacBook Pro", "Notebook"));
    }

    @AfterEach
    void limparAmbiente() {
        database.close();
    }

    @Test
    @DisplayName("Deve localizar idSql no MapeamentoId, aprovar OS no SQLite sem gerar outbox, bloquear eco SHA-256 e postar telemetria")
    void deveSincronizarAprovacaoDoClienteParaSqliteEBloquearEco() {
        OrdemServico os = criarOrdemAguardandoAprovacao();
        String idMongo = "6750ab12cd34ef5601020304";
        mapeamentoRepositorio.registrarOuAtualizar(
                SincronizadorOsOdmParaOrm.ENTIDADE_ORDEM_SERVICO,
                os.getId(),
                idMongo,
                "hash-inicial-orm");

        String payload = """
                {"aprovado":true,"comentario":"Pode seguir com a troca da bateria.","idMongo":"%s","protocolo":"%s"}
                """.formatted(idMongo, os.getProtocolo()).trim();
        String hash = antiLoopService.calcularHashSha256(payload);

        EventoCrud evento = EventoCrud.criar(
                EventoCrud.ORIGEM_API,
                SincronizadorOsOdmParaOrm.ENTIDADE_ORDEM_SERVICO,
                "ATUALIZACAO",
                null,
                idMongo,
                hash,
                payload);

        boolean aplicada = sincronizador.processarMensagemRecebida(evento.paraJson());

        assertTrue(aplicada);
        OrdemServico atualizada = ordemRepositorio.buscarPorId(os.getId()).orElseThrow();
        assertEquals(StatusOrdemServico.EM_EXECUCAO, atualizada.getStatus());
        assertEquals(Boolean.TRUE, atualizada.getAprovadaPeloCliente());
        assertEquals("Pode seguir com a troca da bateria.", atualizada.getComentarioCliente());
        // Garante que sync reverso NAO gera novo EventoOutbox (evita loop infinito)
        assertTrue(outboxRepositorio.listarPendentes().isEmpty());

        MapeamentoId mapaAtualizado = mapeamentoRepositorio
                .buscarPorEntidadeEIdMongo(SincronizadorOsOdmParaOrm.ENTIDADE_ORDEM_SERVICO, idMongo)
                .orElseThrow();
        assertEquals(hash, mapaAtualizado.getUltimoHash());

        assertEquals(1, telemetriasRegistradas.size());
        RegistroTelemetria tel = telemetriasRegistradas.get(0);
        assertEquals(SincronizadorOsOdmParaOrm.DIRECAO_ODM_PARA_ORM, tel.direcao());
        assertEquals(os.getId(), tel.idSql());
        assertEquals(idMongo, tel.idMongo());
        assertEquals("SUCESSO", tel.status());
        assertEquals(hash, tel.hashConteudo());
        assertEquals(CanaisRedis.CANAL_OS_ODM_PARA_ORM, tel.canalRedis());
        assertTrue(tel.latenciaMs() >= 1);

        // Reenvio do mesmo evento (mesmo hash SHA-256) deve ser bloqueado pelo anti-loop
        boolean ecoAplicado = sincronizador.processarMensagemRecebida(evento.paraJson());
        assertFalse(ecoAplicado);
        assertEquals(2, telemetriasRegistradas.size());
        assertEquals("BLOQUEADO_ANTILOOP", telemetriasRegistradas.get(1).status());
    }

    @Test
    @DisplayName("Deve sincronizar solicitacao de revisao (aprovado=false) transitando para EM_DIAGNOSTICO")
    void deveSincronizarSolicitacaoRevisaoParaEmDiagnostico() {
        OrdemServico os = criarOrdemAguardandoAprovacao();
        String idMongo = "6750ab12cd34ef5609090909";
        mapeamentoRepositorio.registrarOuAtualizar(
                SincronizadorOsOdmParaOrm.ENTIDADE_ORDEM_SERVICO,
                os.getId(),
                idMongo,
                "hash-anterior");

        String payload = """
                {"aprovado":false,"comentario":"Revisar desconto nas pecas.","idMongo":"%s","protocolo":"%s"}
                """.formatted(idMongo, os.getProtocolo()).trim();
        String hash = antiLoopService.calcularHashSha256(payload);

        EventoCrud evento = EventoCrud.criar(
                EventoCrud.ORIGEM_API,
                SincronizadorOsOdmParaOrm.ENTIDADE_ORDEM_SERVICO,
                "ATUALIZACAO",
                null,
                idMongo,
                hash,
                payload);

        assertTrue(sincronizador.processarMensagemRecebida(evento.paraJson()));
        OrdemServico atualizada = ordemRepositorio.buscarPorId(os.getId()).orElseThrow();
        assertEquals(StatusOrdemServico.EM_DIAGNOSTICO, atualizada.getStatus());
        assertEquals(Boolean.FALSE, atualizada.getAprovadaPeloCliente());
        assertEquals("Revisar desconto nas pecas.", atualizada.getComentarioCliente());
    }

    @Test
    @DisplayName("Deve ignorar eventos originados do proprio desktop ou sem MapeamentoId correspondente")
    void deveIgnorarEventoDaPropriaOrigemOuSemMapeamento() {
        EventoCrud eventoDesktop = EventoCrud.criar(
                EventoCrud.ORIGEM_DESKTOP,
                SincronizadorOsOdmParaOrm.ENTIDADE_ORDEM_SERVICO,
                "ATUALIZACAO",
                1,
                "mongo-1",
                "hash-1",
                "{\"aprovado\":true}");
        assertFalse(sincronizador.processarMensagemRecebida(eventoDesktop.paraJson()));

        EventoCrud eventoSemMapa = EventoCrud.criar(
                EventoCrud.ORIGEM_API,
                SincronizadorOsOdmParaOrm.ENTIDADE_ORDEM_SERVICO,
                "ATUALIZACAO",
                null,
                "mongo-inexistente",
                "hash-2",
                "{\"aprovado\":true}");
        assertFalse(sincronizador.processarMensagemRecebida(eventoSemMapa.paraJson()));
        assertEquals(1, telemetriasRegistradas.size());
        assertEquals("ERRO", telemetriasRegistradas.get(0).status());
    }

    private OrdemServico criarOrdemAguardandoAprovacao() {
        OrdemServico os = ordemRepositorio.criar(new OrdemServico(
                cliente, ativo, null, PrioridadeOS.ALTA,
                "Troca de bateria inchada", "Autonomia reduzida", "", 650.0));
        os.transicionarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        os.transicionarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        return ordemRepositorio.atualizar(os);
    }
}
