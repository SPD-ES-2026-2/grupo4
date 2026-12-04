package br.ufg.inf.ordemsync.api.modelo;

import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.annotation.TypeAlias;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.convert.NoOpDbRefResolver;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("Testes de polimorfismo ODM (@TypeAlias) e Jackson 3 das 4 fichas tecnicas")
class FichaTecnicaPolimorfismoTest {

    private MappingMongoConverter mongoConverter;
    private JsonMapper jsonMapper;

    @BeforeEach
    void configurarConversoresOffline() {
        MongoCustomConversions conversoes = new MongoCustomConversions(List.of());
        MongoMappingContext contexto = new MongoMappingContext();
        contexto.setSimpleTypeHolder(conversoes.getSimpleTypeHolder());
        contexto.setInitialEntitySet(Set.of(
                AtivoDocumento.class,
                FichaTecnicaBase.class,
                FichaEletronico.class,
                FichaVeiculo.class,
                FichaPredialClimatizacao.class,
                FichaServicoGeral.class,
                AtributoDinamico.class));
        contexto.afterPropertiesSet();

        mongoConverter = new MappingMongoConverter(NoOpDbRefResolver.INSTANCE, contexto);
        mongoConverter.setCustomConversions(conversoes);
        mongoConverter.afterPropertiesSet();
        jsonMapper = JsonMapper.builder().build();
    }

    @Test
    @DisplayName("Deve declarar @TypeAlias estavel em cada uma das 4 subclasses de FichaTecnicaBase")
    void deveDeclararTypeAliasNasQuatroSubclasses() {
        assertEquals("ficha_eletronico", FichaEletronico.class.getAnnotation(TypeAlias.class).value());
        assertEquals("ficha_veiculo", FichaVeiculo.class.getAnnotation(TypeAlias.class).value());
        assertEquals("ficha_predial_climatizacao",
                FichaPredialClimatizacao.class.getAnnotation(TypeAlias.class).value());
        assertEquals("ficha_servico_geral", FichaServicoGeral.class.getAnnotation(TypeAlias.class).value());
    }

    @Test
    @DisplayName("Deve gravar _class=@TypeAlias e reconstituir FichaEletronico via MappingMongoConverter")
    void deveSerializarEReconstituirFichaEletronicoNoOdm() {
        FichaEletronico ficha = new FichaEletronico(
                "SN-NB-9988", "Intel Core i7-1365U", "16 GB", "512 GB NVMe",
                "Ubuntu 24.04", "Bivolt", "Carregador USB-C", "Tela sem riscos");
        AtivoDocumento ativo = new AtivoDocumento(
                "cli-1", "ELETRONICO", "SN-NB-9988", "Dell", "Latitude 5440", "Notebook", ficha);

        Document bson = new Document();
        mongoConverter.write(ativo, bson);

        Document fichaBson = bson.get("fichaTecnica", Document.class);
        assertNotNull(fichaBson);
        assertEquals("ficha_eletronico", fichaBson.getString("_class"));
        assertEquals("Intel Core i7-1365U", fichaBson.getString("processador"));

        AtivoDocumento lido = mongoConverter.read(AtivoDocumento.class, bson);
        FichaEletronico fichaLida = assertInstanceOf(FichaEletronico.class, lido.getFichaTecnica());
        assertEquals("SN-NB-9988", fichaLida.getNumeroSerie());
        assertEquals("16 GB", fichaLida.getMemoriaRam());
        assertEquals("ELETRONICO", fichaLida.obterTipoFicha());
    }

    @Test
    @DisplayName("Deve gravar _class=@TypeAlias e reconstituir FichaVeiculo via MappingMongoConverter")
    void deveSerializarEReconstituirFichaVeiculoNoOdm() {
        FichaVeiculo ficha = new FichaVeiculo(
                "ABC1D23", "9BRBL3HE8P0123456", 2024, 34500, "Flex", "Prata", "Revisao periodica");
        AtivoDocumento ativo = new AtivoDocumento(
                "cli-2", "VEICULO", "ABC1D23", "Toyota", "Corolla XEi", "Frota comercial", ficha);

        Document bson = new Document();
        mongoConverter.write(ativo, bson);

        Document fichaBson = bson.get("fichaTecnica", Document.class);
        assertNotNull(fichaBson);
        assertEquals("ficha_veiculo", fichaBson.getString("_class"));
        assertEquals(34500, fichaBson.getInteger("quilometragem"));

        AtivoDocumento lido = mongoConverter.read(AtivoDocumento.class, bson);
        FichaVeiculo fichaLida = assertInstanceOf(FichaVeiculo.class, lido.getFichaTecnica());
        assertEquals("ABC1D23", fichaLida.getPlaca());
        assertEquals(2024, fichaLida.getAnoFabricacao());
        assertEquals("VEICULO", fichaLida.obterTipoFicha());
    }

    @Test
    @DisplayName("Deve gravar _class=@TypeAlias e reconstituir FichaPredialClimatizacao via MappingMongoConverter")
    void deveSerializarEReconstituirFichaPredialClimatizacaoNoOdm() {
        FichaPredialClimatizacao ficha = new FichaPredialClimatizacao(
                24000, "220V Monofasico", "R-32", "Bloco C - 3o andar",
                "Laboratorio de Redes", "125 PSI", "Condensadora externa");
        AtivoDocumento ativo = new AtivoDocumento(
                "cli-3", "PREDIAL_CLIMATIZACAO", "PAT-AC-24K", "Daikin", "EcoSwing", "Split Inverter", ficha);

        Document bson = new Document();
        mongoConverter.write(ativo, bson);

        Document fichaBson = bson.get("fichaTecnica", Document.class);
        assertNotNull(fichaBson);
        assertEquals("ficha_predial_climatizacao", fichaBson.getString("_class"));
        assertEquals(24000, fichaBson.getInteger("capacidadeBtu"));

        AtivoDocumento lido = mongoConverter.read(AtivoDocumento.class, bson);
        FichaPredialClimatizacao fichaLida = assertInstanceOf(
                FichaPredialClimatizacao.class, lido.getFichaTecnica());
        assertEquals("R-32", fichaLida.getTipoGasRefrigerante());
        assertEquals("PREDIAL_CLIMATIZACAO", fichaLida.obterTipoFicha());
    }

    @Test
    @DisplayName("Deve gravar _class=@TypeAlias e reconstituir FichaServicoGeral com Attribute Pattern")
    void deveSerializarEReconstituirFichaServicoGeralAttributePattern() {
        FichaServicoGeral ficha = new FichaServicoGeral(
                List.of(
                        new AtributoDinamico("potencia_nominal", "5.5", "kWp"),
                        new AtributoDinamico("tensao_string", "600", "VDC"),
                        new AtributoDinamico("grau_protecao", "IP65", "")),
                "Inversor fotovoltaico trifasico");
        AtivoDocumento ativo = new AtivoDocumento(
                "cli-4", "ENERGIA_SOLAR", "INV-SOL-01", "Fronius", "Primo GEN24", "Inversor", ficha);

        Document bson = new Document();
        mongoConverter.write(ativo, bson);

        Document fichaBson = bson.get("fichaTecnica", Document.class);
        assertNotNull(fichaBson);
        assertEquals("ficha_servico_geral", fichaBson.getString("_class"));

        AtivoDocumento lido = mongoConverter.read(AtivoDocumento.class, bson);
        FichaServicoGeral fichaLida = assertInstanceOf(FichaServicoGeral.class, lido.getFichaTecnica());
        assertEquals(3, fichaLida.getAtributos().size());
        assertEquals("potencia_nominal", fichaLida.getAtributos().get(0).getChave());
        assertEquals("5.5", fichaLida.getAtributos().get(0).getValor());
        assertEquals("kWp", fichaLida.getAtributos().get(0).getUnidade());
        assertEquals("SERVICO_GERAL", fichaLida.obterTipoFicha());
    }

    @Test
    @DisplayName("Deve preservar polimorfismo das 4 fichas tecnicas na serializacao e desserializacao JSON")
    void devePreservarPolimorfismoNoJackson3() {
        List<FichaTecnicaBase> fichas = List.of(
                new FichaEletronico("SN-1", "Ryzen 7", "32 GB", "1 TB", "Linux", "Bivolt", "Fonte", "OK"),
                new FichaVeiculo("XYZ9K88", "CHASSI-1", 2025, 12000, "Hibrido", "Branco", "OK"),
                new FichaPredialClimatizacao(18000, "220V", "R-410A", "Sala 10", "Auditorio", "110 PSI", "OK"),
                new FichaServicoGeral(List.of(new AtributoDinamico("vazao", "450", "L/h")), "Bomba"));

        for (FichaTecnicaBase original : fichas) {
            String json = jsonMapper.writeValueAsString(original);
            FichaTecnicaBase restaurada = jsonMapper.readValue(json, FichaTecnicaBase.class);
            assertEquals(original.getClass(), restaurada.getClass());
            assertEquals(original.obterTipoFicha(), restaurada.obterTipoFicha());
        }
    }
}
