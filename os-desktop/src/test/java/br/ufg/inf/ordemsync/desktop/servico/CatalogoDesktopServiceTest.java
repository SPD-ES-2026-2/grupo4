package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.CatalogoItem;
import br.ufg.inf.ordemsync.orm.CatalogoItemRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.EventoOutbox;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.TipoCatalogoItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Testes do CatalogoDesktopService (CRUD local e registro atomico no Outbox)")
class CatalogoDesktopServiceTest {

    private Database database;
    private OutboxRepositorio outboxRepositorio;
    private CatalogoDesktopService service;

    @BeforeEach
    void configurar() {
        database = Database.abrirEmMemoria();
        CatalogoItemRepositorio catalogoRepositorio = new CatalogoItemRepositorio(database.getConnectionSource());
        outboxRepositorio = new OutboxRepositorio(database.getConnectionSource());
        service = new CatalogoDesktopService(database, catalogoRepositorio, outboxRepositorio);
    }

    @AfterEach
    void encerrar() {
        database.close();
    }

    @Test
    @DisplayName("Deve cadastrar, atualizar e remover item do catalogo gravando eventos correspondentes no Outbox")
    void deveExecutarCrudCatalogoComOutbox() {
        CatalogoItem criado = service.cadastrar(
                new CatalogoItem("pec-100", "Fonte ATX 600W", TipoCatalogoItem.PECA, "un", 299.90, 5));
        assertEquals("PEC-100", criado.getCodigo());
        assertEquals("UN", criado.getUnidadeMedida());

        criado.setValorUnitarioPadrao(319.90);
        CatalogoItem atualizado = service.atualizar(criado);
        assertEquals(319.90, atualizado.getValorUnitarioPadrao(), 0.001);

        service.remover(criado.getId());

        List<EventoOutbox> eventos = outboxRepositorio.listarPendentes();
        assertEquals(3, eventos.size());
        assertEquals(CatalogoDesktopService.ENTIDADE_CATALOGO, eventos.get(0).getEntidade());
        assertEquals(OperacaoOutbox.CRIACAO, eventos.get(0).getOperacao());
        assertEquals(OperacaoOutbox.ATUALIZACAO, eventos.get(1).getOperacao());
        assertEquals(OperacaoOutbox.EXCLUSAO, eventos.get(2).getOperacao());
    }

    @Test
    @DisplayName("Deve impedir cadastro com codigo duplicado ou valor negativo")
    void deveValidarCodigoDuplicadoEValoresInvalidos() {
        service.cadastrar(new CatalogoItem("SRV-50", "Limpeza interna", TipoCatalogoItem.SERVICO, "HR", 90.0, 0));

        assertThrows(IllegalArgumentException.class, () -> service.cadastrar(
                new CatalogoItem("srv-50", "Outro servico", TipoCatalogoItem.SERVICO, "HR", 100.0, 0)));
        assertThrows(IllegalArgumentException.class, () -> service.cadastrar(
                new CatalogoItem("SRV-51", "Servico invalido", TipoCatalogoItem.SERVICO, "HR", -10.0, 0)));
    }
}
