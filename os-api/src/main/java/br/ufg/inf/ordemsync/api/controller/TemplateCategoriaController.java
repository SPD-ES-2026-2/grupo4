package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.TemplateCategoriaRequisicao;
import br.ufg.inf.ordemsync.api.dto.TemplateCategoriaResposta;
import br.ufg.inf.ordemsync.api.servico.TemplateCategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST para consulta e extensao de templates de categoria em {@code /api/v1/templates-categoria},
 * suportando negociacao de conteudo JSON e XML.
 */
@RestController
@RequestMapping(
        value = "/api/v1/templates-categoria",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Templates de Categoria", description = "Checklists por setor e criacao de categorias customizadas")
public class TemplateCategoriaController {

    private final TemplateCategoriaService templateService;

    /**
     * Inicializa o controlador com o servico de templates de categoria.
     *
     * @param templateService servico de regras de negocio de templates
     */
    public TemplateCategoriaController(TemplateCategoriaService templateService) {
        this.templateService = templateService;
    }

    /**
     * Lista todos os templates de categoria disponiveis (padroes do sistema e customizados).
     *
     * @return lista de templates ordenada por nome de exibicao
     */
    @GetMapping
    @Operation(summary = "Listar templates de categoria",
            description = "Retorna todos os templates de checklist e campos tecnicos por setor.")
    @ApiResponse(responseCode = "200", description = "Templates retornados com sucesso")
    public ResponseEntity<List<TemplateCategoriaResposta>> listar() {
        return ResponseEntity.ok(templateService.listarTodos());
    }

    /**
     * Consulta um template de categoria pelo identificador do MongoDB.
     *
     * @param id identificador do template
     * @return template encontrado
     */
    @GetMapping("/{id}")
    @Operation(summary = "Buscar template por ID",
            description = "Retorna os detalhes de um template pelo identificador MongoDB.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Template encontrado"),
            @ApiResponse(responseCode = "404", description = "Template nao encontrado")
    })
    public ResponseEntity<TemplateCategoriaResposta> buscarPorId(@PathVariable String id) {
        return ResponseEntity.ok(templateService.buscarPorId(id));
    }

    /**
     * Consulta um template pelo codigo unico da categoria.
     *
     * @param codigo codigo da categoria (ex.: {@code ELETRONICO}, {@code VEICULO})
     * @return template encontrado
     */
    @GetMapping("/por-codigo/{codigo}")
    @Operation(summary = "Buscar template por codigo",
            description = "Localiza o template de checklist correspondente ao codigo da categoria.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Template encontrado"),
            @ApiResponse(responseCode = "404", description = "Template nao encontrado")
    })
    public ResponseEntity<TemplateCategoriaResposta> buscarPorCodigo(@PathVariable String codigo) {
        return ResponseEntity.ok(templateService.buscarPorCodigo(codigo));
    }

    /**
     * Cria uma nova categoria customizada com checklist e campos tecnicos proprios.
     *
     * @param requisicao dados validados do template customizado
     * @return resposta HTTP 201 com cabecalho {@code Location} e template criado
     */
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Criar template customizado",
            description = "Cadastra uma nova categoria de ativo com checklist e campos tecnicos proprios.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Template criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "409", description = "Codigo de categoria ja cadastrado")
    })
    public ResponseEntity<TemplateCategoriaResposta> criar(
            @Valid @RequestBody TemplateCategoriaRequisicao requisicao) {
        TemplateCategoriaResposta criado = templateService.criar(requisicao);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(localizacao).body(criado);
    }
}
