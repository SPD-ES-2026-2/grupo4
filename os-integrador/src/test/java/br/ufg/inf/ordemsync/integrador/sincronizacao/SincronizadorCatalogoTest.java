package br.ufg.inf.ordemsync.integrador.sincronizacao;

import br.ufg.inf.ordemsync.integrador.canonico.CatalogoCanonico;
import br.ufg.inf.ordemsync.integrador.canonico.OrdemServicoCanonica;
import br.ufg.inf.ordemsync.integrador.evento.EventoCrud;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoId;
import br.ufg.inf.ordemsync.integrador.mapeamento.MapeamentoIdRepositorio;
import br.ufg.inf.ordemsync.integrador.redis.CanaisRedis;
import br.ufg.inf.ordemsync.orm.CatalogoItem;
import br.ufg.inf.ordemsync.orm.CatalogoItemRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.TipoCatalogoItem;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes de sincronizacao de CatalogoCanonico e orcamento de OS via Redis Pub/Sub")
class SincronizadorCatalogoTest {

    private Database database;
    private CatalogoItemRepositorio catalogoRepositorio;
    private OutboxRepositorio outboxRepositorio;
    private MapeamentoIdRepositorio mapeamentoRepositorio;
    private AntiLoopHashService antiLoopService;
    private List<String> mensagensPublicadas;
    private List<String> canaisPublicados;

    @BeforeEach
    void configurar() {
        database = Database.abrirEmMemoria();
        database.criarTabelas(MapeamentoId.class);
        catalogoRepositorio = new CatalogoItemRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        mapeamentoRepositorio = new MapeamentoIdRepositorio(database.getConnectionSource());
        antiLoopService = new AntiLoopHashService();
        mensagensPublicadas = new ArrayList<>();
        canaisPublicados = new ArrayList<>();
    }

    @AfterEach
    void encerrar() {
        database.close();
    }

    @Test
    @DisplayName("Deve drenar Outbox de catalogo para o canal Redis e sincronizar bidirecionalmente com anti-loop")
    void deveSincronizarCatalogoBidirecionalmenteComAntiLoop() throws Exception {
        List<CatalogoCanonico> criadosNaApi = new ArrayList<>();
        DestinoApiCatalogo destinoFalso = new DestinoApiCatalogo() {
            @Override
            public String criar(CatalogoCanonico item) {
                criadosNaApi.add(item);
                return "mongo-cat-1";
            }

            @Override
            public String atualizar(String idMongo, CatalogoCanonico item) {
                return idMongo;
            }

            @Override
            public Optional<String> buscarIdPorCodigo(String codigo) {
                return Optional.empty();
            }

            @Override
            public void remover(String idMongo) {
            }
        };

        SincronizadorCatalogo sincronizador = new SincronizadorCatalogo(
                catalogoRepositorio,
                outboxRepositorio,
                mapeamentoRepositorio,
                (canal, mensagem) -> {
                    canaisPublicados.add(canal);
                    mensagensPublicadas.add(mensagem);
                },
                destinoFalso,
                antiLoopService);

        CatalogoItem item = catalogoRepositorio.criar(
                new CatalogoItem("PEC-010", "Memoria DDR4 16GB", TipoCatalogoItem.PECA, "UN", 240.0, 15));
        String payloadSql = new ObjectMapper().writeValueAsString(item);
        outboxRepositorio.registrar(
                SincronizadorCatalogo.ENTIDADE_CATALOGO, item.getId(), OperacaoOutbox.CRIACAO, payloadSql);

        int enviados = sincronizador.processarOutboxPendentes();
        assertEquals(1, enviados);
        assertEquals(CanaisRedis.CANAL_CATALOGO, canaisPublicados.get(0));

        // Consome mensagem publicada (Desktop -> API)
        assertTrue(sincronizador.processarMensagemRecebida(mensagensPublicadas.get(0)));
        assertEquals(1, criadosNaApi.size());
        assertEquals("PEC-010", criadosNaApi.get(0).getCodigo());

        // Eco da mesma mensagem deve ser bloqueado pelo AntiLoopHashService
        assertFalse(sincronizador.processarMensagemRecebida(mensagensPublicadas.get(0)));

        // Evento vindo da API -> SQLite cria novo item localmente
        CatalogoCanonico vindoDaApi = new CatalogoCanonico(
                null, "mongo-cat-2", "SRV-020", "Limpeza Quimica", "SERVICO", "UN", 180.0, 0, null);
        EventoCrud eventoApi = EventoCrud.criar(
                EventoCrud.ORIGEM_API,
                SincronizadorCatalogo.ENTIDADE_CATALOGO,
                OperacaoOutbox.CRIACAO.name(),
                null,
                "mongo-cat-2",
                vindoDaApi.calcularHashSha256(),
                vindoDaApi.paraJson());

        assertTrue(sincronizador.processarMensagemRecebida(eventoApi.paraJson()));
        assertTrue(catalogoRepositorio.buscarPorCodigo("SRV-020").isPresent());
    }

    @Test
    @DisplayName("Deve propagar itens de orcamento no payload outbox de OrdemServicoCanonica e alterar hash SHA-256")
    void devePropagarItensNoModeloCanonicoEAlterarHashSha256() {
        String payloadSemItens = """
                {
                  "id": 10,
                  "protocolo": "OS-2026-0042",
                  "status": "EM_DIAGNOSTICO",
                  "prioridade": "ALTA",
                  "titulo": "Revisao geral",
                  "problemaRelatado": "Superaquecimento",
                  "valorEstimado": 300.0,
                  "valorTotal": 0.0,
                  "itens": []
                }
                """;
        String payloadComItens = """
                {
                  "id": 10,
                  "protocolo": "OS-2026-0042",
                  "status": "EM_DIAGNOSTICO",
                  "prioridade": "ALTA",
                  "titulo": "Revisao geral",
                  "problemaRelatado": "Superaquecimento",
                  "valorEstimado": 300.0,
                  "valorTotal": 420.0,
                  "itens": [
                    {
                      "catalogoItemIdSql": 1,
                      "codigo": "PEC-010",
                      "nome": "Cooler 120mm",
                      "tipo": "PECA",
                      "unidadeMedida": "UN",
                      "quantidade": 2.0,
                      "valorUnitario": 150.0,
                      "desconto": 0.0,
                      "subtotal": 300.0
                    },
                    {
                      "catalogoItemIdSql": 2,
                      "codigo": "SRV-020",
                      "nome": "Troca de pasta termica",
                      "tipo": "SERVICO",
                      "unidadeMedida": "UN",
                      "quantidade": 1.0,
                      "valorUnitario": 120.0,
                      "desconto": 0.0,
                      "subtotal": 120.0
                    }
                  ]
                }
                """;

        OrdemServicoCanonica semItens = OrdemServicoCanonica.dePayloadOutbox(payloadSemItens, "os-m1", null, null, null);
        OrdemServicoCanonica comItens = OrdemServicoCanonica.dePayloadOutbox(payloadComItens, "os-m1", null, null, null);

        assertEquals(0, semItens.getItens().size());
        assertEquals(2, comItens.getItens().size());
        assertEquals(420.0, comItens.getValorTotal(), 0.001);
        assertEquals("PEC-010", comItens.getItens().get(0).getCodigo());
        assertNotEquals(semItens.calcularHashSha256(), comItens.calcularHashSha256());
    }
}
