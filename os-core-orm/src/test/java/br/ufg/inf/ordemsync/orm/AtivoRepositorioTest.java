package br.ufg.inf.ordemsync.orm;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do repositorio SQLite AtivoRepositorio (relacao 1:N Cliente -> Ativo)")
class AtivoRepositorioTest {

    private Database database;
    private ClienteRepositorio clienteRepositorio;
    private AtivoRepositorio ativoRepositorio;

    @BeforeEach
    void configurarBancoEmMemoria() {
        database = Database.abrirEmMemoria();
        clienteRepositorio = new ClienteRepositorio(database.getConnectionSource());
        ativoRepositorio = new AtivoRepositorio(database.getConnectionSource());
    }

    @AfterEach
    void fecharBanco() {
        database.close();
    }

    @Test
    @DisplayName("Deve persistir multiplos ativos vinculados a um mesmo cliente (relacao 1:N)")
    void devePersistirRelacaoUmParaMuitosClienteAtivo() {
        Cliente clienteA = clienteRepositorio.criar(
                new Cliente("Mariana Costa", "111.222.333-44", "(62) 99999-1111", "mariana@exemplo.com", "Goiania"));
        Cliente clienteB = clienteRepositorio.criar(
                new Cliente("Carlos Silva", "555.666.777-88", "(62) 98888-2222", "carlos@exemplo.com", "Anapolis"));

        Ativo notebook = ativoRepositorio.criar(new Ativo(
                clienteA, CategoriaAtivo.ELETRONICO, "SN-DELL-001", "Dell", "Latitude 5440", "Notebook corporativo"));
        Ativo carro = ativoRepositorio.criar(new Ativo(
                clienteA, CategoriaAtivo.VEICULO, "ABC1D23", "Toyota", "Corolla XEi", "Sedan da frota"));
        Ativo split = ativoRepositorio.criar(new Ativo(
                clienteA, CategoriaAtivo.PREDIAL_CLIMATIZACAO, "PAT-AC-900", "Daikin", "Split Inverter 18000", "Sala reuniao"));
        ativoRepositorio.criar(new Ativo(
                clienteB, CategoriaAtivo.SERVICO_GERAL, "GER-500", "Honda", "Gerador EU22i", "Gerador portatil"));

        assertNotNull(notebook.getId());
        assertNotNull(carro.getId());
        assertNotNull(split.getId());

        List<Ativo> ativosClienteA = ativoRepositorio.buscarPorClienteId(clienteA.getId());
        assertEquals(3, ativosClienteA.size());
        for (Ativo ativo : ativosClienteA) {
            assertNotNull(ativo.getCliente());
            assertEquals(clienteA.getId(), ativo.getCliente().getId());
            assertEquals("Mariana Costa", ativo.getCliente().getNome());
        }

        List<Ativo> ativosClienteB = ativoRepositorio.buscarPorClienteId(clienteB.getId());
        assertEquals(1, ativosClienteB.size());
        assertEquals("GER-500", ativosClienteB.get(0).getIdentificadorUnico());
    }

    @Test
    @DisplayName("Deve consultar ativos por identificador unico, categoria e termo textual")
    void deveConsultarAtivosPorFiltros() {
        Cliente cliente = clienteRepositorio.criar(
                new Cliente("Oficina Central", "12.345.678/0001-90", "(62) 3200-1000", "contato@oficina.com", "Setor Sul"));

        ativoRepositorio.criar(new Ativo(
                cliente, CategoriaAtivo.ELETRONICO, "SN-LEN-777", "Lenovo", "ThinkPad T14", "Diagnostico"));
        ativoRepositorio.criar(new Ativo(
                cliente, CategoriaAtivo.VEICULO, "XYZ9K88", "Fiat", "Strada Endurance", "Utilitario"));

        Optional<Ativo> porIdentificador = ativoRepositorio.buscarPorIdentificadorUnico("XYZ9K88");
        assertTrue(porIdentificador.isPresent());
        assertEquals(CategoriaAtivo.VEICULO, porIdentificador.get().getCategoria());
        assertEquals("Oficina Central", porIdentificador.get().getCliente().getNome());

        List<Ativo> veiculos = ativoRepositorio.buscarPorCategoria(CategoriaAtivo.VEICULO);
        assertEquals(1, veiculos.size());
        assertEquals("Strada Endurance", veiculos.get(0).getModelo());

        List<Ativo> buscaThinkPad = ativoRepositorio.buscarPorTermo("ThinkPad");
        assertEquals(1, buscaThinkPad.size());
        assertEquals("SN-LEN-777", buscaThinkPad.get(0).getIdentificadorUnico());
    }

    @Test
    @DisplayName("Deve impedir cadastro de ativo com identificador unico duplicado")
    void deveImpedirIdentificadorUnicoDuplicado() {
        Cliente cliente = clienteRepositorio.criar(
                new Cliente("Empresa Alfa", "98.765.432/0001-11", "(62) 3333-4444", "alfa@exemplo.com", "Centro"));

        ativoRepositorio.criar(new Ativo(
                cliente, CategoriaAtivo.ELETRONICO, "PAT-DUPLICADO", "HP", "ProBook 450", "Primeiro"));

        Ativo duplicado = new Ativo(
                cliente, CategoriaAtivo.ELETRONICO, "PAT-DUPLICADO", "HP", "EliteBook 840", "Segundo");

        assertThrows(PersistenciaException.class, () -> ativoRepositorio.criar(duplicado));
    }

    @Test
    @DisplayName("Deve impedir criacao de ativo sem cliente proprietario vinculado")
    void deveExigirClienteProprietario() {
        Ativo semCliente = new Ativo(
                null, CategoriaAtivo.SERVICO_GERAL, "ORFAO-001", "Generico", "Modelo X", "Sem dono");

        assertThrows(PersistenciaException.class, () -> ativoRepositorio.criar(semCliente));
    }
}
