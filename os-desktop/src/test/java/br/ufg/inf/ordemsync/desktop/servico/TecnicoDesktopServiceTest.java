package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.EventoOutbox;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.Tecnico;
import br.ufg.inf.ordemsync.orm.TecnicoRepositorio;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes do servico desktop TecnicoDesktopService (SQLite + Outbox)")
class TecnicoDesktopServiceTest {

    private Database database;
    private TecnicoRepositorio tecnicoRepositorio;
    private OutboxRepositorio outboxRepositorio;
    private TecnicoDesktopService service;

    @BeforeEach
    void inicializar() {
        database = Database.abrirEmMemoria();
        tecnicoRepositorio = new TecnicoRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        service = new TecnicoDesktopService(tecnicoRepositorio, outboxRepositorio);
    }

    @AfterEach
    void encerrar() {
        database.close();
    }

    @Test
    @DisplayName("Deve cadastrar, atualizar e remover tecnico registrando eventos no Outbox")
    void deveRegistrarEventosOutboxParaTecnico() {
        Tecnico criado = service.cadastrar(new Tecnico("Fernanda Alves", "Refrigeracao", "CFT-GO-5501", true));
        assertNotNull(criado.getId());

        criado.setAtivo(false);
        service.atualizar(criado);
        service.remover(criado.getId());

        List<EventoOutbox> eventos = outboxRepositorio.listarPendentes();
        assertEquals(3, eventos.size());
        assertEquals(TecnicoDesktopService.ENTIDADE_TECNICO, eventos.get(0).getEntidade());
        assertEquals(OperacaoOutbox.CRIACAO, eventos.get(0).getOperacao());
        assertEquals(OperacaoOutbox.ATUALIZACAO, eventos.get(1).getOperacao());
        assertEquals(OperacaoOutbox.EXCLUSAO, eventos.get(2).getOperacao());
        assertTrue(eventos.get(0).getPayloadJson().contains("CFT-GO-5501"));
    }

    @Test
    @DisplayName("Deve rejeitar tecnico com campos obrigatorios vazios ou registro duplicado")
    void deveValidarCamposEUnicidadeDeRegistro() {
        assertThrows(IllegalArgumentException.class,
                () -> service.cadastrar(new Tecnico("", "Eletronica", "REG-1", true)));

        service.cadastrar(new Tecnico("Marcos Dias", "Automotiva", "REG-UNICO", true));
        assertThrows(IllegalArgumentException.class,
                () -> service.cadastrar(new Tecnico("Outro", "Automotiva", "REG-UNICO", true)));
    }
}
