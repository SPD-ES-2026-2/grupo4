package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.EventoOutbox;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do servico desktop de clientes com gravacao de EventoOutbox")
class ClienteDesktopServiceTest {

    private Database database;
    private OutboxRepositorio outboxRepositorio;
    private ClienteDesktopService service;

    @BeforeEach
    void preparar() {
        database = Database.abrirEmMemoria();
        ClienteRepositorio clienteRepositorio = new ClienteRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        service = new ClienteDesktopService(clienteRepositorio, outboxRepositorio);
    }

    @AfterEach
    void encerrar() {
        if (database != null) {
            database.close();
        }
    }

    @Test
    @DisplayName("Deve cadastrar, atualizar e remover cliente registrando eventos correspondentes no outbox")
    void deveRegistrarEventosOutboxEmTodoCrud() {
        Cliente criado = service.cadastrar(new Cliente(
                "Fernanda Lima",
                "222.333.444-55",
                "(62) 98111-2233",
                "fernanda@exemplo.com",
                "Setor Bueno"));

        criado.setTelefone("(62) 98111-9999");
        service.atualizar(criado);
        service.remover(criado.getId());

        List<EventoOutbox> eventos = outboxRepositorio.listarPorEntidadeEId(
                ClienteDesktopService.ENTIDADE_CLIENTE, criado.getId());

        assertEquals(3, eventos.size());
        assertEquals(OperacaoOutbox.CRIACAO, eventos.get(0).getOperacao());
        assertEquals(OperacaoOutbox.ATUALIZACAO, eventos.get(1).getOperacao());
        assertEquals(OperacaoOutbox.EXCLUSAO, eventos.get(2).getOperacao());
        assertTrue(eventos.get(0).getPayloadJson().contains("Fernanda Lima"));
        assertEquals(3, service.contarEventosPendentes());
    }

    @Test
    @DisplayName("Deve rejeitar cadastro sem nome ou com documento repetido")
    void deveValidarRegrasObrigatorias() {
        assertThrows(IllegalArgumentException.class,
                () -> service.cadastrar(new Cliente("  ", "111.111.111-11", "", "", "")));

        service.cadastrar(new Cliente("Cliente Um", "111.111.111-11", "", "", ""));
        assertThrows(IllegalArgumentException.class,
                () -> service.cadastrar(new Cliente("Cliente Dois", "111.111.111-11", "", "", "")));
    }
}
