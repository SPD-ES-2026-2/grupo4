package br.ufg.inf.ordemsync.api.modelo;

import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.convert.NoOpDbRefResolver;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do MigradorSchemaOS (migracao automatica de documentos v1 para v2 na leitura)")
class MigradorSchemaOSTest {

    private MigradorSchemaOS migrador;
    private MappingMongoConverter mongoConverter;

    @BeforeEach
    void configurar() {
        migrador = new MigradorSchemaOS();

        MongoCustomConversions conversoes = new MongoCustomConversions(List.of());
        MongoMappingContext contexto = new MongoMappingContext();
        contexto.setSimpleTypeHolder(conversoes.getSimpleTypeHolder());
        contexto.setInitialEntitySet(Set.of(
                OrdemServicoDocumento.class,
                ClienteResumo.class,
                AtivoResumo.class,
                TecnicoResumo.class,
                LaudoTecnicoEmbutido.class,
                EventoLinhaTempo.class,
                FichaTecnicaBase.class,
                FichaEletronico.class,
                FichaVeiculo.class,
                FichaPredialClimatizacao.class,
                FichaServicoGeral.class));
        contexto.afterPropertiesSet();

        mongoConverter = new MappingMongoConverter(NoOpDbRefResolver.INSTANCE, contexto);
        mongoConverter.setCustomConversions(conversoes);
        mongoConverter.afterPropertiesSet();
    }

    @Test
    @DisplayName("Deve converter documento BSON legado v1 com campos planos para Extended References v2 na leitura")
    void deveMigrarDocumentoBsonLegadoV1ParaV2() {
        Document bsonV1 = new Document()
                .append("_id", "os-legada-01")
                .append("protocolo", "OS-2025-0042")
                .append("versaoSchema", 1)
                .append("status", "EM_DIAGNOSTICO")
                .append("clienteId", "cli-10")
                .append("clienteNome", "Empresa Legada Ltda")
                .append("clienteDocumento", "12.345.678/0001-99")
                .append("ativoId", "atv-20")
                .append("ativoMarca", "Daikin")
                .append("ativoDescricao", "Split Inverter 24000 BTU")
                .append("categoria", "PREDIAL_CLIMATIZACAO")
                .append("tecnicoId", "tec-30")
                .append("tecnicoNome", "Joao Tecnico")
                .append("descricaoProblema", "Unidade externa nao aciona o compressor");

        migrador.migrarDocumentoBson(bsonV1);
        OrdemServicoDocumento convertido = mongoConverter.read(OrdemServicoDocumento.class, bsonV1);
        OrdemServicoDocumento migrado = migrador.migrarSeNecessario(convertido);

        assertEquals(2, migrado.getVersaoSchema());
        assertEquals(PrioridadeOS.NORMAL, migrado.getPrioridade());
        assertEquals("PREDIAL_CLIMATIZACAO", migrado.getCategoria());
        assertEquals("Unidade externa nao aciona o compressor", migrado.getProblemaRelatado());
        assertNotNull(migrado.getCliente());
        assertEquals("cli-10", migrado.getCliente().getId());
        assertEquals("Empresa Legada Ltda", migrado.getCliente().getNome());
        assertNotNull(migrado.getAtivo());
        assertEquals("atv-20", migrado.getAtivo().getId());
        assertEquals("Split Inverter 24000 BTU", migrado.getAtivo().getModelo());
        assertNotNull(migrado.getTecnico());
        assertEquals("Joao Tecnico", migrado.getTecnico().getNome());

        assertNotNull(migrado.getLinhaDoTempo());
        assertTrue(migrado.getLinhaDoTempo().stream().anyMatch(e -> "ABERTURA".equals(e.getTipo())));
        assertTrue(migrado.getLinhaDoTempo().stream().anyMatch(e -> "MIGRACAO_SCHEMA".equals(e.getTipo())));
    }

    @Test
    @DisplayName("Deve migrar objeto OrdemServicoDocumento v1 sem prioridade, categoria e linhaDoTempo para v2")
    void deveMigrarObjetoOrdemServicoV1ParaV2() {
        OrdemServicoDocumento docV1 = new OrdemServicoDocumento();
        docV1.setId("os-v1-objeto");
        docV1.setProtocolo("OS-2025-0099");
        docV1.setVersaoSchema(1);
        docV1.setStatus(StatusOrdemServico.ABERTA);
        docV1.setPrioridade(null);
        docV1.setCategoria(null);
        docV1.setValorEstimado(null);
        docV1.setAtivo(new AtivoResumo("atv-1", 1, "ELETRONICO", "SN-01", "Dell", "XPS"));
        docV1.setLinhaDoTempo(List.of());

        OrdemServicoDocumento resultado = migrador.migrarSeNecessario(docV1);

        assertEquals(2, resultado.getVersaoSchema());
        assertEquals(PrioridadeOS.NORMAL, resultado.getPrioridade());
        assertEquals("ELETRONICO", resultado.getCategoria());
        assertEquals(BigDecimal.ZERO, resultado.getValorEstimado());
        assertEquals(2, resultado.getLinhaDoTempo().size());
        assertEquals("MIGRACAO_SCHEMA", resultado.getLinhaDoTempo().get(1).getTipo());
    }

    @Test
    @DisplayName("Deve manter documento ja na versao 2 inalterado (operacao idempotente)")
    void deveSerIdempotenteParaDocumentoJaNaVersao2() {
        OrdemServicoDocumento docV2 = new OrdemServicoDocumento();
        docV2.setId("os-v2-ok");
        docV2.setProtocolo("OS-2026-0001");
        docV2.setVersaoSchema(2);
        docV2.setStatus(StatusOrdemServico.EM_EXECUCAO);
        docV2.setPrioridade(PrioridadeOS.URGENTE);
        docV2.adicionarEventoLinhaTempo(new EventoLinhaTempo(
                Instant.now(), "ABERTURA", null, "ABERTA", "OS aberta", "PortalWeb"));

        migrador.migrarSeNecessario(docV2);

        assertEquals(2, docV2.getVersaoSchema());
        assertEquals(1, docV2.getLinhaDoTempo().size());
        assertFalse(docV2.getLinhaDoTempo().stream().anyMatch(e -> "MIGRACAO_SCHEMA".equals(e.getTipo())));
    }
}
