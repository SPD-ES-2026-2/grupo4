package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.AtivoRequisicao;
import br.ufg.inf.ordemsync.api.dto.AtivoResposta;
import br.ufg.inf.ordemsync.api.servico.AtivoService;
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
 * Controlador REST para gestao de ativos e fichas tecnicas polimorficas sob {@code /api/v1/ativos},
 * suportando negociacao de conteudo JSON e XML.
 */
@RestController
@RequestMapping(
        value = "/api/v1/ativos",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Ativos", description = "Cadastro e consulta de ativos 1:N com fichas tecnicas polimorficas")
public class AtivoController {

    private final AtivoService ativoService;

    /**
     * Inicializa o controlador com o servico de ativos.
     *
     * @param ativoService servico de regras de negocio de ativos
     */
    public AtivoController(AtivoService ativoService) {
        this.ativoService = ativoService;
    }

    /**
     * Lista ativos cadastrados com filtros opcionais por cliente, categoria e termo textual.
     *
     * @param clienteId identificador opcional do cliente no MongoDB
     * @param categoria codigo opcional da categoria
     * @param termo     trecho opcional para filtragem textual
     * @return lista de ativos em JSON ou XML
     */
    @GetMapping
    @Operation(summary = "Listar ativos",
            description = "Retorna ativos cadastrados com filtros opcionais por cliente, categoria ou termo.")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public ResponseEntity<List<AtivoResposta>> listar(
            @RequestParam(required = false) String clienteId,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String termo) {
        return ResponseEntity.ok(ativoService.listar(clienteId, categoria, termo));
    }

    /**
     * Consulta um ativo especifico pelo identificador do MongoDB.
     *
     * @param id identificador do ativo
     * @return ativo encontrado com sua ficha tecnica polimorfica
     */
    @GetMapping("/{id}")
    @Operation(summary = "Buscar ativo por ID", description = "Retorna os dados e a ficha tecnica de um ativo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ativo encontrado"),
            @ApiResponse(responseCode = "404", description = "Ativo nao encontrado")
    })
    public ResponseEntity<AtivoResposta> buscarPorId(@PathVariable String id) {
        return ResponseEntity.ok(ativoService.buscarPorId(id));
    }

    /**
     * Consulta um ativo pelo identificador unico (serial, placa ou patrimonio).
     *
     * @param identificadorUnico identificador unico do ativo
     * @return ativo encontrado
     */
    @GetMapping("/por-identificador")
    @Operation(summary = "Buscar ativo por identificador unico",
            description = "Localiza um ativo pelo numero de serie, placa ou patrimonio.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ativo encontrado"),
            @ApiResponse(responseCode = "404", description = "Ativo nao encontrado")
    })
    public ResponseEntity<AtivoResposta> buscarPorIdentificador(@RequestParam String identificadorUnico) {
        return ResponseEntity.ok(ativoService.buscarPorIdentificadorUnico(identificadorUnico));
    }

    /**
     * Cadastra um novo ativo na colecao MongoDB.
     *
     * @param requisicao dados validados do ativo
     * @return resposta HTTP 201 com cabecalho {@code Location} e corpo do ativo criado
     */
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Cadastrar ativo",
            description = "Cria um novo ativo vinculado a um cliente com ficha tecnica polimorfica.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ativo criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "404", description = "Cliente proprietario nao encontrado"),
            @ApiResponse(responseCode = "409", description = "Identificador unico ja cadastrado")
    })
    public ResponseEntity<AtivoResposta> criar(@Valid @RequestBody AtivoRequisicao requisicao) {
        AtivoResposta criado = ativoService.criar(requisicao);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(localizacao).body(criado);
    }

    /**
     * Atualiza integralmente os dados de um ativo existente.
     *
     * @param id         identificador do ativo no MongoDB
     * @param requisicao dados atualizados do ativo
     * @return ativo atualizado
     */
    @PutMapping(value = "/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Atualizar ativo", description = "Atualiza dados e ficha tecnica de um ativo existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ativo atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "404", description = "Ativo ou cliente nao encontrado"),
            @ApiResponse(responseCode = "409", description = "Identificador unico ja em uso por outro ativo")
    })
    public ResponseEntity<AtivoResposta> atualizar(
            @PathVariable String id,
            @Valid @RequestBody AtivoRequisicao requisicao) {
        return ResponseEntity.ok(ativoService.atualizar(id, requisicao));
    }

    /**
     * Remove um ativo pelo identificador.
     *
     * @param id identificador do ativo no MongoDB
     * @return resposta HTTP 204 sem corpo
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Remover ativo", description = "Remove um ativo da colecao MongoDB.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Ativo removido com sucesso"),
            @ApiResponse(responseCode = "404", description = "Ativo nao encontrado")
    })
    public ResponseEntity<Void> remover(@PathVariable String id) {
        ativoService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
