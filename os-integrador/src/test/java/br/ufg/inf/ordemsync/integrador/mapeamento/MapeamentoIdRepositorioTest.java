package br.ufg.inf.ordemsync.integrador.mapeamento;

import br.ufg.inf.ordemsync.orm.Database;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes de persistencia SQLite para MapeamentoId")
class MapeamentoIdRepositorioTest {

    private Database database;
    private MapeamentoIdRepositorio repositorio;

    @BeforeEach
    void preparar() {
        database = Database.abrirEmMemoria();
        database.criarTabelas(MapeamentoId.class);
        repositorio = new MapeamentoIdRepositorio(database.getConnectionSource());
    }

    @AfterEach
    void encerrar() {
        if (database != null) {
            database.close();
        }
    }

    @Test
    @DisplayName("Deve correlacionar ID SQLite e ID MongoDB e atualizar o ultimo hash sem duplicar registro")
    void deveRegistrarEAtualizarMapeamento() {
        MapeamentoId criado = repositorio.registrarOuAtualizar("CLIENTE", 7, "6750abc7", "hash-v1");
        MapeamentoId atualizado = repositorio.registrarOuAtualizar("CLIENTE", 7, "6750abc7", "hash-v2");

        assertEquals(criado.getId(), atualizado.getId());
        assertEquals(1L, repositorio.contar());

        Optional<MapeamentoId> porSql = repositorio.buscarPorEntidadeEIdSql("CLIENTE", 7);
        Optional<MapeamentoId> porMongo = repositorio.buscarPorEntidadeEIdMongo("CLIENTE", "6750abc7");

        assertTrue(porSql.isPresent());
        assertTrue(porMongo.isPresent());
        assertEquals("hash-v2", porSql.get().getUltimoHash());
        assertEquals(7, porMongo.get().getIdSql());
    }
}
