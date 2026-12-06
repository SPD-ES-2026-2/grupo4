package br.ufg.inf.ordemsync.integrador.canonico;

import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.LaudoTecnico;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.PrioridadeOS;
import br.ufg.inf.ordemsync.orm.Tecnico;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("Testes do modelo canonico OrdemServicoCanonica (conversao SQL, JSON e SHA-256)")
class OrdemServicoCanonicaTest {

    @Test
    @DisplayName("Deve converter OrdemServico + LaudoTecnico SQLite para OrdemServicoCanonica com hash SHA-256 deterministico")
    void deveConverterSqlParaCanonicoECalcularHashDeterministico() {
        Cliente cliente = new Cliente("Lucas Ferreira", "333.444.555-66", "(62) 99999-2222", "lucas@ex.com", "Goiania");
        cliente.setId(10);
        Ativo ativo = new Ativo(cliente, CategoriaAtivo.ELETRONICO, "SN-LEN-99", "Lenovo", "ThinkPad T14", "Notebook");
        ativo.setId(20);
        Tecnico tecnico = new Tecnico("Beatriz Souza", "Hardware", "CFT-4455", true);
        tecnico.setId(30);

        OrdemServico os = new OrdemServico(
                cliente, ativo, tecnico, PrioridadeOS.ALTA,
                "Troca de ventoinha", "Ruido intenso no cooler", "Urgente", 240.0);
        os.setId(40);
        os.setProtocolo("OS-2026-0015");

        LaudoTecnico laudo = new LaudoTecnico(
                os, "Rolamento da ventoinha travado", "Acumulo de poeira", "Substituicao do cooler", 90, "Testado");

        OrdemServicoCanonica canonico = OrdemServicoCanonica.deOrdemServicoSql(
                os, laudo, "os-mongo-1", "cli-mongo-1", "atv-mongo-1", "tec-mongo-1");

        String json = canonico.paraJson();
        OrdemServicoCanonica restaurado = OrdemServicoCanonica.deJson(json);

        assertEquals("OS-2026-0015", restaurado.getProtocolo());
        assertEquals("ELETRONICO", restaurado.getCategoria());
        assertEquals("Lucas Ferreira", restaurado.getClienteNome());
        assertEquals("ThinkPad T14", restaurado.getAtivoModelo());
        assertNotNull(restaurado.getLaudoTecnico());
        assertEquals(90, restaurado.getLaudoTecnico().getGarantiaDias());
        assertEquals(canonico.calcularHashSha256(), restaurado.calcularHashSha256());

        restaurado.getLaudoTecnico().setGarantiaDias(180);
        assertNotEquals(canonico.calcularHashSha256(), restaurado.calcularHashSha256());
    }
}
