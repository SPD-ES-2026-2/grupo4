package br.ufg.inf.ordemsync.integrador.canonico;

import br.ufg.inf.ordemsync.orm.Cliente;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do modelo canonico ClienteCanonico e hash SHA-256 anti-loop")
class ClienteCanonicoTest {

    @Test
    @DisplayName("Deve converter ida e volta entre Cliente SQLite e ClienteCanonico preservando atributos")
    void deveConverterIdaEVoltaComClienteSql() {
        Cliente original = new Cliente(
                "Lucas Ferreira",
                "444.555.666-77",
                "(62) 99333-4455",
                "lucas@exemplo.com",
                "Av. T-63, Jardim America");
        original.setId(42);

        ClienteCanonico canonico = ClienteCanonico.deClienteSql(original, "6750mongo123");
        String json = canonico.paraJson();
        ClienteCanonico desserializado = ClienteCanonico.deJson(json);
        Cliente convertido = desserializado.paraClienteSql();

        assertEquals(42, convertido.getId());
        assertEquals("6750mongo123", desserializado.getIdMongo());
        assertEquals("Lucas Ferreira", convertido.getNome());
        assertEquals("444.555.666-77", convertido.getDocumento());
        assertEquals("(62) 99333-4455", convertido.getTelefone());
        assertEquals("lucas@exemplo.com", convertido.getEmail());
        assertEquals("Av. T-63, Jardim America", convertido.getEndereco());
    }

    @Test
    @DisplayName("Deve produzir o mesmo hash SHA-256 para dados equivalentes independente dos IDs")
    void deveCalcularHashDeterministicoAntiLoop() {
        ClienteCanonico sql = new ClienteCanonico(
                1, null, "  Camila Rocha  ", "111.222.333-44", "(62) 99999-0000", "camila@exemplo.com", "Centro",
                "2026-12-01T10:00:00Z");
        ClienteCanonico mongo = new ClienteCanonico(
                null, "6750abc", "Camila Rocha", "111.222.333-44", "(62) 99999-0000", "camila@exemplo.com", "Centro",
                "2026-12-02T15:30:00Z");

        String hashSql = sql.calcularHashSha256();
        String hashMongo = mongo.calcularHashSha256();

        assertEquals(64, hashSql.length());
        assertEquals(hashSql, hashMongo);
        assertTrue(sql.possuiMesmoConteudo(hashMongo));

        mongo.setTelefone("(62) 98888-1111");
        assertNotEquals(hashSql, mongo.calcularHashSha256());
        assertFalse(sql.possuiMesmoConteudo(mongo.calcularHashSha256()));
    }
}
