package br.ufg.inf.ordemsync.orm;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do repositorio SQLite TecnicoRepositorio")
class TecnicoRepositorioTest {

    private Database database;
    private TecnicoRepositorio tecnicoRepositorio;

    @BeforeEach
    void configurarBancoEmMemoria() {
        database = Database.abrirEmMemoria();
        tecnicoRepositorio = new TecnicoRepositorio(database.getConnectionSource());
    }

    @AfterEach
    void fecharBanco() {
        database.close();
    }

    @Test
    @DisplayName("Deve criar, consultar por registro profissional, atualizar e listar tecnicos ativos")
    void deveExecutarCrudEFiltrarAtivos() {
        Tecnico t1 = tecnicoRepositorio.criar(new Tecnico("Rafael Mendes", "Climatizacao", "CFT-GO-1001", true));
        Tecnico t2 = tecnicoRepositorio.criar(new Tecnico("Beatriz Lima", "Eletronica", "CREA-GO-2002", false));

        assertNotNull(t1.getId());
        assertNotNull(t2.getId());

        Optional<Tecnico> encontrado = tecnicoRepositorio.buscarPorRegistroProfissional("CFT-GO-1001");
        assertTrue(encontrado.isPresent());
        assertEquals("Rafael Mendes", encontrado.get().getNome());

        List<Tecnico> ativos = tecnicoRepositorio.listarAtivos();
        assertEquals(1, ativos.size());
        assertEquals("Rafael Mendes", ativos.get(0).getNome());

        t2.setAtivo(true);
        tecnicoRepositorio.atualizar(t2);
        assertEquals(2, tecnicoRepositorio.listarAtivos().size());

        List<Tecnico> porNome = tecnicoRepositorio.buscarPorNomeContendo("Beatriz");
        assertEquals(1, porNome.size());
        assertEquals("CREA-GO-2002", porNome.get(0).getRegistroProfissional());

        assertTrue(tecnicoRepositorio.removerPorId(t1.getId()));
        assertFalse(tecnicoRepositorio.buscarPorId(t1.getId()).isPresent());
    }

    @Test
    @DisplayName("Deve impedir cadastro de tecnicos com o mesmo registro profissional")
    void deveImpedirRegistroProfissionalDuplicado() {
        tecnicoRepositorio.criar(new Tecnico("Joao Pedro", "Mecanica", "REG-999", true));
        Tecnico duplicado = new Tecnico("Outro Tecnico", "Eletrica", "REG-999", true);

        assertThrows(PersistenciaException.class, () -> tecnicoRepositorio.criar(duplicado));
    }
}
