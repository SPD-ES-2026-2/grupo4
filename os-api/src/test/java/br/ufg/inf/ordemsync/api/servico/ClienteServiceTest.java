package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.ClienteRequisicao;
import br.ufg.inf.ordemsync.api.dto.ClienteResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.RecursoNaoEncontradoException;
import br.ufg.inf.ordemsync.api.modelo.ClienteDocumento;
import br.ufg.inf.ordemsync.api.repositorio.ClienteMongoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes unitarios do ClienteService (ODM com Mockito)")
class ClienteServiceTest {

    @Mock
    private ClienteMongoRepository repositorio;

    @InjectMocks
    private ClienteService service;

    @Test
    @DisplayName("Deve cadastrar cliente quando documento ainda nao existe")
    void deveCriarClienteComSucesso() {
        ClienteRequisicao requisicao = new ClienteRequisicao(
                10, "Beatriz Mendes", "555.666.777-88", "(62) 99222-3344",
                "beatriz@exemplo.com", "Rua T-30, Setor Bueno");

        when(repositorio.existsByDocumento("555.666.777-88")).thenReturn(false);
        when(repositorio.save(any(ClienteDocumento.class))).thenAnswer(invocacao -> {
            ClienteDocumento doc = invocacao.getArgument(0);
            doc.setId("6750a1b2c3d4e5f6a7b8c9d0");
            return doc;
        });

        ClienteResposta resposta = service.criar(requisicao);

        assertEquals("6750a1b2c3d4e5f6a7b8c9d0", resposta.id());
        assertEquals(10, resposta.idSql());
        assertEquals("Beatriz Mendes", resposta.nome());
        assertNotNull(resposta.criadoEm());
        verify(repositorio).save(any(ClienteDocumento.class));
    }

    @Test
    @DisplayName("Deve lancar conflito ao tentar cadastrar cliente com documento duplicado")
    void deveLancarConflitoQuandoDocumentoDuplicado() {
        ClienteRequisicao requisicao = new ClienteRequisicao(
                null, "Duplicado", "555.666.777-88", "", "", "");
        when(repositorio.existsByDocumento("555.666.777-88")).thenReturn(true);

        assertThrows(ConflitoNegocioException.class, () -> service.criar(requisicao));
        verify(repositorio, never()).save(any());
    }

    @Test
    @DisplayName("Deve listar clientes filtrando por trecho do nome quando informado")
    void deveListarComFiltroPorNome() {
        ClienteDocumento doc = new ClienteDocumento(
                "Rafael Oliveira", "111.222.333-44", "(62) 99000-0000", "rafael@exemplo.com", "Centro");
        doc.setId("id-1");
        doc.setCriadoEm(Instant.now());
        doc.setAtualizadoEm(Instant.now());

        when(repositorio.findByNomeContainingIgnoreCaseOrderByNomeAsc("Rafael"))
                .thenReturn(List.of(doc));

        List<ClienteResposta> lista = service.listar(" Rafael ");

        assertEquals(1, lista.size());
        assertEquals("Rafael Oliveira", lista.get(0).nome());
    }

    @Test
    @DisplayName("Deve atualizar cliente existente e preservar criadoEm")
    void deveAtualizarClienteExistente() {
        Instant criacao = Instant.parse("2026-10-01T10:00:00Z");
        ClienteDocumento existente = new ClienteDocumento(
                "Nome Antigo", "123.123.123-00", "", "", "");
        existente.setId("mongo-1");
        existente.setCriadoEm(criacao);
        existente.setAtualizadoEm(criacao);

        when(repositorio.findById("mongo-1")).thenReturn(Optional.of(existente));
        when(repositorio.findByDocumento("123.123.123-00")).thenReturn(Optional.of(existente));
        when(repositorio.save(any(ClienteDocumento.class))).thenAnswer(inv -> inv.getArgument(0));

        ClienteResposta resposta = service.atualizar("mongo-1", new ClienteRequisicao(
                null, "Nome Atualizado", "123.123.123-00", "(62) 98888-7777", "novo@exemplo.com", "Setor Marista"));

        assertEquals("Nome Atualizado", resposta.nome());
        assertEquals(criacao, resposta.criadoEm());
    }

    @Test
    @DisplayName("Deve lancar RecursoNaoEncontradoException ao remover cliente inexistente")
    void deveFalharAoRemoverInexistente() {
        when(repositorio.existsById("inexistente")).thenReturn(false);

        assertThrows(RecursoNaoEncontradoException.class, () -> service.remover("inexistente"));
        verify(repositorio, never()).deleteById(any());
    }
}
