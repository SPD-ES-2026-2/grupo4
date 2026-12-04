package br.ufg.inf.ordemsync.api.config;

import br.ufg.inf.ordemsync.api.modelo.TemplateCategoriaDocumento;
import br.ufg.inf.ordemsync.api.repositorio.TemplateCategoriaMongoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do CommandLineRunner idempotente InicializadorTemplatesCategoria")
class InicializadorTemplatesCategoriaTest {

    @Mock
    private TemplateCategoriaMongoRepository repositorio;

    @InjectMocks
    private InicializadorTemplatesCategoria inicializador;

    @Test
    @DisplayName("Deve popular exatamente os 4 templates iniciais quando a colecao estiver vazia")
    void devePopularQuatroTemplatesIniciais() {
        when(repositorio.existsByCodigoCategoria(anyString())).thenReturn(false);

        inicializador.run();

        ArgumentCaptor<TemplateCategoriaDocumento> captor = ArgumentCaptor.forClass(TemplateCategoriaDocumento.class);
        verify(repositorio, times(4)).save(captor.capture());

        List<TemplateCategoriaDocumento> salvos = captor.getAllValues();
        Set<String> codigos = salvos.stream()
                .map(TemplateCategoriaDocumento::getCodigoCategoria)
                .collect(Collectors.toSet());

        assertEquals(Set.of("ELETRONICO", "VEICULO", "PREDIAL_CLIMATIZACAO", "SERVICO_GERAL"), codigos);
    }

    @Test
    @DisplayName("Deve ser idempotente e nao duplicar templates ja existentes na colecao")
    void deveSerIdempotenteQuandoTemplatesJaExistirem() {
        when(repositorio.existsByCodigoCategoria(anyString())).thenReturn(true);

        inicializador.run();

        verify(repositorio, never()).save(any());
    }
}
