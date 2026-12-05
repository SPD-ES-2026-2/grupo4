package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.AtivoRequisicao;
import br.ufg.inf.ordemsync.api.dto.AtivoResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.RecursoNaoEncontradoException;
import br.ufg.inf.ordemsync.api.modelo.AtivoDocumento;
import br.ufg.inf.ordemsync.api.modelo.AtributoDinamico;
import br.ufg.inf.ordemsync.api.modelo.FichaServicoGeral;
import br.ufg.inf.ordemsync.api.repositorio.AtivoMongoRepository;
import br.ufg.inf.ordemsync.api.repositorio.ClienteMongoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes unitarios da camada de servico AtivoService")
class AtivoServiceTest {

    @Mock
    private AtivoMongoRepository ativoRepositorio;

    @Mock
    private ClienteMongoRepository clienteRepositorio;

    @InjectMocks
    private AtivoService service;

    @Test
    @DisplayName("Deve cadastrar ativo com ficha tecnica polimorfica quando cliente existir")
    void deveCadastrarAtivoComFichaPolimorfica() {
        when(clienteRepositorio.existsById("cli-10")).thenReturn(true);
        when(ativoRepositorio.existsByIdentificadorUnico("PAT-777")).thenReturn(false);
        when(ativoRepositorio.save(any(AtivoDocumento.class))).thenAnswer(inv -> {
            AtivoDocumento doc = inv.getArgument(0);
            doc.setId("ativo-mongo-1");
            return doc;
        });

        FichaServicoGeral ficha = new FichaServicoGeral(
                List.of(new AtributoDinamico("vazao", "120", "L/min")), "Bomba hidraulica");
        AtivoRequisicao req = new AtivoRequisicao(
                null, "cli-10", null, "servico_geral", "PAT-777",
                "Schneider", "BCR-2000", "Bomba de recalque", ficha);

        AtivoResposta resposta = service.criar(req);

        assertEquals("ativo-mongo-1", resposta.id());
        assertEquals("SERVICO_GERAL", resposta.categoria());
        FichaServicoGeral fichaSalva = assertInstanceOf(FichaServicoGeral.class, resposta.fichaTecnica());
        assertEquals(1, fichaSalva.getAtributos().size());
    }

    @Test
    @DisplayName("Deve lancar RecursoNaoEncontradoException quando cliente proprietario nao existir")
    void deveFalharQuandoClienteNaoExistir() {
        when(clienteRepositorio.existsById("cli-inexistente")).thenReturn(false);

        AtivoRequisicao req = new AtivoRequisicao(
                null, "cli-inexistente", null, "ELETRONICO", "SN-01",
                "Dell", "OptiPlex", "", null);

        assertThrows(RecursoNaoEncontradoException.class, () -> service.criar(req));
    }

    @Test
    @DisplayName("Deve lancar ConflitoNegocioException quando identificador unico ja estiver cadastrado")
    void deveFalharQuandoIdentificadorUnicoDuplicado() {
        when(clienteRepositorio.existsById("cli-10")).thenReturn(true);
        when(ativoRepositorio.existsByIdentificadorUnico("SN-DUPLICADO")).thenReturn(true);

        AtivoRequisicao req = new AtivoRequisicao(
                null, "cli-10", null, "ELETRONICO", "SN-DUPLICADO",
                "HP", "ProBook", "", null);

        assertThrows(ConflitoNegocioException.class, () -> service.criar(req));
    }
}
