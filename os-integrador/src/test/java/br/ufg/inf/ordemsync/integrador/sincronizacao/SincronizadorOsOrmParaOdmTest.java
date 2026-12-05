package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.OrdemServicoCanonica;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do SincronizadorOsOrmParaOdm (upsert ORM -> ODM, MapeamentoId e anti-loop SHA-256)")
class SincronizadorOsOrmParaOdmTest {

    private Database database;
    private MapeamentoIdRepositorio mapeamentoRepositorio;
    private AntiLoopHashService antiLoopService;
    private DestinoApiSimulado destinoApi;
    private SincronizadorOsOrmParaOdm sincronizador;

    @BeforeEach
    void configurar() {
        database = Database.abrirEmMemoria();
        database.criarTabelas(MapeamentoId.class);
        mapeamentoRepositorio = new MapeamentoIdRepositorio(database.getConnectionSource());
        antiLoopService = new AntiLoopHashService();
        destinoApi = new DestinoApiSimulado();
        sincronizador = new SincronizadorOsOrmParaOdm(mapeamentoRepositorio, destinoApi, antiLoopService);
    }

    @AfterEach
    void encerrar() {
        database.close();
    }

    @Test
    @DisplayName("Deve criar OS na os-api via POST quando nova, gravar MapeamentoId e bloquear eco com mesmo hash")
    void deveCriarOsNaApiGravarMapeamentoEBloquearEco() {
        mapeamentoRepositorio.registrarOuAtualizar("CLIENTE", 1, "cli-mongo-1", "hc");
        mapeamentoRepositorio.registrarOuAtualizar("ATIVO", 2, "atv-mongo-2", "ha");

        OrdemServicoCanonica canonico = criarCanonicoExemplo(50, "OS-2026-0050", "ABERTA");
        String hash = canonico.calcularHashSha256();
        EventoCrud evento = EventoCrud.criar(
                EventoCrud.ORIGEM_DESKTOP, "ORDEM_SERVICO", OperacaoOutbox.CRIACAO.name(),
                50, null, hash, canonico.paraJson());

        boolean aplicado = sincronizador.processarMensagemRecebida(evento.paraJson());
        assertTrue(aplicado);

        assertEquals(1, destinoApi.criadas.size());
        assertEquals(0, destinoApi.atualizadas.size());
        assertEquals("cli-mongo-1", destinoApi.criadas.get(0).getClienteIdMongo());
        assertEquals("atv-mongo-2", destinoApi.criadas.get(0).getAtivoIdMongo());

        MapeamentoId salvo = mapeamentoRepositorio.buscarPorEntidadeEIdSql("ORDEM_SERVICO", 50).orElseThrow();
        assertEquals("os-mongo-50", salvo.getIdMongo());
        assertEquals(hash, salvo.getUltimoHash());

        boolean ecoAplicado = sincronizador.processarMensagemRecebida(evento.paraJson());
        assertFalse(ecoAplicado);
        assertEquals(1, destinoApi.criadas.size());
    }

    @Test
    @DisplayName("Deve fazer upsert via PUT quando a OS ja existe por protocolo na os-api")
    void deveAtualizarViaPutQuandoJaExistirNaApi() {
        destinoApi.idsPorProtocolo.put("OS-2026-0051", "os-mongo-existente");

        OrdemServicoCanonica canonico = criarCanonicoExemplo(51, "OS-2026-0051", "EM_EXECUCAO");
        canonico.setLaudoTecnico(new OrdemServicoCanonica.LaudoCanonico(
                "Fonte queimada", "Oscilacao eletrica", "Troca da fonte", 90, "OK", null, null));
        String hash = canonico.calcularHashSha256();

        EventoCrud evento = EventoCrud.criar(
                EventoCrud.ORIGEM_DESKTOP, "ORDEM_SERVICO", OperacaoOutbox.ATUALIZACAO.name(),
                51, null, hash, canonico.paraJson());

        boolean aplicado = sincronizador.processarMensagemRecebida(evento.paraJson());
        assertTrue(aplicado);

        assertEquals(0, destinoApi.criadas.size());
        assertEquals(1, destinoApi.atualizadas.size());
        assertEquals("os-mongo-existente", destinoApi.idsAtualizados.get(0));

        MapeamentoId mapeamento = mapeamentoRepositorio.buscarPorEntidadeEIdSql("ORDEM_SERVICO", 51).orElseThrow();
        assertEquals("os-mongo-existente", mapeamento.getIdMongo());
        assertEquals(hash, mapeamento.getUltimoHash());
    }

    private OrdemServicoCanonica criarCanonicoExemplo(Integer idSql, String protocolo, String status) {
        OrdemServicoCanonica c = new OrdemServicoCanonica();
        c.setIdSql(idSql);
        c.setProtocolo(protocolo);
        c.setStatus(status);
        c.setPrioridade("ALTA");
        c.setCategoria("ELETRONICO");
        c.setTitulo("Reparo de fonte");
        c.setProblemaRelatado("Equipamento sem energia");
        c.setValorEstimado(300.0);
        c.setClienteIdSql(1);
        c.setClienteNome("Joao");
        c.setClienteDocumento("111.222.333-44");
        c.setAtivoIdSql(2);
        c.setAtivoIdentificadorUnico("SN-2026");
        c.setAtivoMarca("Dell");
        c.setAtivoModelo("Latitude");
        return c;
    }

    private static class DestinoApiSimulado implements DestinoApiOrdemServico {
        final List<OrdemServicoCanonica> criadas = new ArrayList<>();
        final List<OrdemServicoCanonica> atualizadas = new ArrayList<>();
        final List<String> idsAtualizados = new ArrayList<>();
        final Map<String, String> idsPorProtocolo = new HashMap<>();

        @Override
        public String criar(OrdemServicoCanonica ordem) {
            criadas.add(ordem);
            String id = "os-mongo-" + ordem.getIdSql();
            idsPorProtocolo.put(ordem.getProtocolo(), id);
            return id;
        }

        @Override
        public String atualizar(String idMongo, OrdemServicoCanonica ordem) {
            atualizadas.add(ordem);
            idsAtualizados.add(idMongo);
            return idMongo;
        }

        @Override
        public Optional<String> buscarIdPorProtocolo(String protocolo) {
            return Optional.ofNullable(idsPorProtocolo.get(protocolo));
        }

        @Override
        public void remover(String idMongo) {
            idsPorProtocolo.values().removeIf(id -> id.equals(idMongo));
        }
    }
}
