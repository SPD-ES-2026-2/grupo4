package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do servico desktop AtivoDesktopService (SQLite + Outbox)")
class AtivoDesktopServiceTest {

    private Database database;
    private ClienteRepositorio clienteRepositorio;
    private AtivoRepositorio ativoRepositorio;
    private OutboxRepositorio outboxRepositorio;
    private AtivoDesktopService service;
    private Cliente clienteBase;

    @BeforeEach
    void inicializar() {
        database = Database.abrirEmMemoria();
        clienteRepositorio = new ClienteRepositorio(database.getConnectionSource());
        ativoRepositorio = new AtivoRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        service = new AtivoDesktopService(ativoRepositorio, clienteRepositorio, outboxRepositorio);
        clienteBase = clienteRepositorio.criar(
                new Cliente("Lucas Nogueira", "321.654.987-00", "(62) 99123-4567", "lucas@exemplo.com", "Goiania"));
    }

    @AfterEach
    void encerrar() {
        database.close();
    }

    @Test
    @DisplayName("Deve cadastrar, atualizar e excluir ativo gravando eventos correspondentes no Outbox")
    void deveRegistrarEventosOutboxNoCicloDeVidaDoAtivo() {
        Ativo criado = service.cadastrar(new Ativo(
                clienteBase, CategoriaAtivo.ELETRONICO, "SN-ASUS-2026", "Asus", "Zenbook 14", "Ultrabook"));
        assertNotNull(criado.getId());

        criado.setDescricaoResumida("Ultrabook com tela OLED");
        service.atualizar(criado);
        service.remover(criado.getId());

        List<EventoOutbox> eventos = outboxRepositorio.listarPendentes();
        assertEquals(3, eventos.size());
        assertEquals(AtivoDesktopService.ENTIDADE_ATIVO, eventos.get(0).getEntidade());
        assertEquals(OperacaoOutbox.CRIACAO, eventos.get(0).getOperacao());
        assertEquals(OperacaoOutbox.ATUALIZACAO, eventos.get(1).getOperacao());
        assertEquals(OperacaoOutbox.EXCLUSAO, eventos.get(2).getOperacao());
        assertTrue(eventos.get(0).getPayloadJson().contains("SN-ASUS-2026"));
    }

    @Test
    @DisplayName("Deve validar obrigatoriedade do cliente e impedir identificador unico duplicado")
    void deveValidarRegrasNegocioDoAtivo() {
        Ativo semCliente = new Ativo(
                null, CategoriaAtivo.VEICULO, "PLACA-01", "VW", "Polo", "Hatch");
        assertThrows(IllegalArgumentException.class, () -> service.cadastrar(semCliente));

        service.cadastrar(new Ativo(
                clienteBase, CategoriaAtivo.VEICULO, "PLACA-UNICA", "VW", "Polo", "Hatch"));

        Ativo duplicado = new Ativo(
                clienteBase, CategoriaAtivo.VEICULO, "PLACA-UNICA", "VW", "Virtus", "Sedan");
        assertThrows(IllegalArgumentException.class, () -> service.cadastrar(duplicado));
    }
}
