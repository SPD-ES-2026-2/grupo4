package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.TecnicoRequisicao;
import br.ufg.inf.ordemsync.api.dto.TecnicoResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.modelo.TecnicoDocumento;
import br.ufg.inf.ordemsync.api.repositorio.TecnicoMongoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes unitarios da camada de servico TecnicoService")
class TecnicoServiceTest {

    @Mock
    private TecnicoMongoRepository repositorio;

    @InjectMocks
    private TecnicoService service;

    @Test
    @DisplayName("Deve cadastrar tecnico com status ativo padrao true quando nao informado")
    void deveCadastrarTecnicoComAtivoPadrao() {
        when(repositorio.existsByRegistroProfissional("CFT-GO-9001")).thenReturn(false);
        when(repositorio.save(any(TecnicoDocumento.class))).thenAnswer(inv -> {
            TecnicoDocumento doc = inv.getArgument(0);
            doc.setId("tec-1");
            return doc;
        });

        TecnicoResposta resposta = service.criar(
                new TecnicoRequisicao(null, "Gustavo Pires", "Climatizacao", "CFT-GO-9001", null));

        assertEquals("tec-1", resposta.id());
        assertTrue(resposta.ativo());
    }

    @Test
    @DisplayName("Deve lancar ConflitoNegocioException para registro profissional duplicado")
    void deveRejeitarRegistroDuplicado() {
        when(repositorio.existsByRegistroProfissional("CREA-GO-123")).thenReturn(true);

        assertThrows(ConflitoNegocioException.class, () -> service.criar(
                new TecnicoRequisicao(null, "Ana", "Eletronica", "CREA-GO-123", true)));
    }
}
