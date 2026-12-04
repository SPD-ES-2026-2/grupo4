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

@DisplayName("Testes de persistencia SQLite/ORMLite para Cliente")
class ClienteRepositorioTest {

    private Database database;
    private ClienteRepositorio repositorio;

    @BeforeEach
    void configurarBancoEmMemoria() {
        database = Database.abrirEmMemoria();
        repositorio = new ClienteRepositorio(database.getConnectionSource());
    }

    @AfterEach
    void encerrarBanco() {
        if (database != null) {
            database.close();
        }
    }

    @Test
    @DisplayName("Deve criar, buscar por ID, atualizar e remover um cliente")
    void deveExecutarCicloCrudCompleto() {
        Cliente cliente = new Cliente(
                "Mariana Souza",
                "123.456.789-00",
                "(62) 99988-1122",
                "mariana.souza@exemplo.com",
                "Rua 10, Setor Oeste, Goiania - GO");

        Cliente salvo = repositorio.criar(cliente);
        assertNotNull(salvo.getId());
        assertNotNull(salvo.getCriadoEm());

        Optional<Cliente> encontrado = repositorio.buscarPorId(salvo.getId());
        assertTrue(encontrado.isPresent());
        assertEquals("Mariana Souza", encontrado.get().getNome());

        salvo.setTelefone("(62) 98877-3344");
        salvo.setEmail("mariana.nova@exemplo.com");
        repositorio.atualizar(salvo);

        Cliente atualizado = repositorio.buscarPorId(salvo.getId()).orElseThrow();
        assertEquals("(62) 98877-3344", atualizado.getTelefone());
        assertEquals("mariana.nova@exemplo.com", atualizado.getEmail());

        assertTrue(repositorio.removerPorId(salvo.getId()));
        assertFalse(repositorio.buscarPorId(salvo.getId()).isPresent());
        assertEquals(0L, repositorio.contar());
    }

    @Test
    @DisplayName("Deve localizar cliente pelo documento unico")
    void deveBuscarPorDocumento() {
        repositorio.criar(new Cliente(
                "Carlos Henrique",
                "11.222.333/0001-44",
                "(62) 3200-1000",
                "contato@carlosinfo.com.br",
                "Av. Goias, Centro"));

        Optional<Cliente> resultado = repositorio.buscarPorDocumento("11.222.333/0001-44");
        assertTrue(resultado.isPresent());
        assertEquals("Carlos Henrique", resultado.get().getNome());
        assertTrue(repositorio.buscarPorDocumento("000.000.000-00").isEmpty());
    }

    @Test
    @DisplayName("Deve impedir cadastro de dois clientes com o mesmo documento")
    void deveImpedirDocumentoDuplicado() {
        repositorio.criar(new Cliente("Joao Pedro", "111.222.333-44", "", "", ""));

        Cliente duplicado = new Cliente("Outro Nome", "111.222.333-44", "", "", "");
        assertThrows(PersistenciaException.class, () -> repositorio.criar(duplicado));
    }

    @Test
    @DisplayName("Deve pesquisar clientes por trecho do nome em ordem alfabetica")
    void devePesquisarPorNomeOrdenado() {
        repositorio.criar(new Cliente("Bruno Silva", "100.000.000-01", "", "", ""));
        repositorio.criar(new Cliente("Ana Silva", "100.000.000-02", "", "", ""));
        repositorio.criar(new Cliente("Lucas Costa", "100.000.000-03", "", "", ""));

        List<Cliente> filtrados = repositorio.buscarPorNomeContendo("Silva");
        assertEquals(2, filtrados.size());
        assertEquals("Ana Silva", filtrados.get(0).getNome());
        assertEquals("Bruno Silva", filtrados.get(1).getNome());
    }
}
