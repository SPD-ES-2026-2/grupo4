package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.CatalogoItemRequisicao;
import br.ufg.inf.ordemsync.api.dto.CatalogoItemResposta;
import br.ufg.inf.ordemsync.api.modelo.TipoCatalogoItem;
import br.ufg.inf.ordemsync.api.servico.CatalogoItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST para gestao do catalogo de pecas e servicos sob {@code /api/v1/catalogo},
 * com suporte a negociacao de conteudo JSON e XML.
 */
@RestController
@RequestMapping(
        value = "/api/v1/catalogo",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Catalogo", description = "CRUD completo de pecas e servicos reutilizaveis para orcamentos N:M")
public class CatalogoItemController {

    private final CatalogoItemService catalogoItemService;

    /**
     * Inicializa o controlador com o servico do catalogo.
     *
     * @param catalogoItemService servico de regras de negocio do catalogo
     */
    public CatalogoItemController(CatalogoItemService catalogoItemService) {
        this.catalogoItemService = catalogoItemService;
    }

    /**
     * Lista itens do catalogo com filtro opcional por tipo ({@code PECA} ou {@code SERVICO}) e termo textual.
     *
     * @param tipo  tipo opcional do item
     * @param termo trecho opcional de codigo ou nome
     * @return lista de itens em JSON ou XML
     */
    @GetMapping
    @Operation(summary = "Listar itens do catalogo",
            description = "Retorna pecas e servicos cadastrados, com filtro opcional por tipo e termo.")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public ResponseEntity<List<CatalogoItemResposta>> listar(
            @RequestParam(required = false) TipoCatalogoItem tipo,
            @RequestParam(required = false) String termo) {
        return ResponseEntity.ok(catalogoItemService.listar(tipo, termo));
    }

    /**
     * Consulta um item de catalogo pelo ObjectId no MongoDB.
     *
     * @param id identificador do item
     * @return item encontrado
     */
    @GetMapping("/{id}")
    @Operation(summary = "Buscar item do catalogo por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Item encontrado"),
            @ApiResponse(responseCode = "404", description = "Item nao encontrado")
    })
    public ResponseEntity<CatalogoItemResposta> buscarPorId(@PathVariable String id) {
        return ResponseEntity.ok(catalogoItemService.buscarPorId(id));
    }

    /**
     * Consulta um item de catalogo pelo codigo unico.
     *
     * @param codigo codigo unico do item (ex.: {@code PEC-001})
     * @return item encontrado
     */
    @GetMapping("/codigo/{codigo}")
    @Operation(summary = "Buscar item do catalogo por codigo unico")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Item encontrado"),
            @ApiResponse(responseCode = "404", description = "Codigo nao encontrado")
    })
    public ResponseEntity<CatalogoItemResposta> buscarPorCodigo(@PathVariable String codigo) {
        return ResponseEntity.ok(catalogoItemService.buscarPorCodigo(codigo));
    }

    /**
     * Cadastra uma nova peca ou servico no catalogo.
     *
     * @param requisicao dados validados do item
     * @return HTTP 201 com {@code Location} e corpo do item criado
     */
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Cadastrar item no catalogo")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Item cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "409", description = "Codigo ja cadastrado")
    })
    public ResponseEntity<CatalogoItemResposta> criar(@Valid @RequestBody CatalogoItemRequisicao requisicao) {
        CatalogoItemResposta criado = catalogoItemService.criar(requisicao);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(localizacao).body(criado);
    }

    /**
     * Atualiza integralmente os dados de um item do catalogo.
     *
     * @param id         identificador no MongoDB
     * @param requisicao novos dados do item
     * @return item atualizado
     */
    @PutMapping(value = "/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Atualizar item do catalogo")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Item atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "404", description = "Item nao encontrado"),
            @ApiResponse(responseCode = "409", description = "Codigo em uso por outro item")
    })
    public ResponseEntity<CatalogoItemResposta> atualizar(
            @PathVariable String id,
            @Valid @RequestBody CatalogoItemRequisicao requisicao) {
        return ResponseEntity.ok(catalogoItemService.atualizar(id, requisicao));
    }

    /**
     * Remove um item de catalogo pelo ID no MongoDB.
     *
     * @param id identificador do item
     * @return HTTP 204 sem corpo
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Remover item do catalogo")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Item removido com sucesso"),
            @ApiResponse(responseCode = "404", description = "Item nao encontrado")
    })
    public ResponseEntity<Void> remover(@PathVariable String id) {
        catalogoItemService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
