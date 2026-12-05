package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.TecnicoRequisicao;
import br.ufg.inf.ordemsync.api.dto.TecnicoResposta;
import br.ufg.inf.ordemsync.api.servico.TecnicoService;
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
 * Controlador REST para gestao de tecnicos sob {@code /api/v1/tecnicos},
 * suportando negociacao de conteudo JSON e XML.
 */
@RestController
@RequestMapping(
        value = "/api/v1/tecnicos",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Tecnicos", description = "Operacoes de cadastro, consulta, atualizacao e exclusao de tecnicos")
public class TecnicoController {

    private final TecnicoService tecnicoService;

    /**
     * Inicializa o controlador com o servico de tecnicos.
     *
     * @param tecnicoService servico de regras de negocio de tecnicos
     */
    public TecnicoController(TecnicoService tecnicoService) {
        this.tecnicoService = tecnicoService;
    }

    /**
     * Lista todos os tecnicos cadastrados com filtro opcional por nome e disponibilidade.
     *
     * @param nome         trecho opcional do nome
     * @param apenasAtivos quando {@code true}, filtra somente tecnicos ativos
     * @return lista de tecnicos em JSON ou XML
     */
    @GetMapping
    @Operation(summary = "Listar tecnicos",
            description = "Retorna tecnicos ordenados por nome, com filtro opcional de nome e status ativo.")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public ResponseEntity<List<TecnicoResposta>> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) Boolean apenasAtivos) {
        return ResponseEntity.ok(tecnicoService.listar(nome, apenasAtivos));
    }

    /**
     * Consulta um tecnico especifico pelo identificador do MongoDB.
     *
     * @param id identificador do tecnico
     * @return dados do tecnico encontrado
     */
    @GetMapping("/{id}")
    @Operation(summary = "Buscar tecnico por ID", description = "Retorna os detalhes de um tecnico pelo ID MongoDB.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tecnico encontrado"),
            @ApiResponse(responseCode = "404", description = "Tecnico nao encontrado")
    })
    public ResponseEntity<TecnicoResposta> buscarPorId(@PathVariable String id) {
        return ResponseEntity.ok(tecnicoService.buscarPorId(id));
    }

    /**
     * Consulta um tecnico pelo numero de registro profissional.
     *
     * @param registroProfissional registro profissional unico
     * @return dados do tecnico encontrado
     */
    @GetMapping("/por-registro")
    @Operation(summary = "Buscar tecnico por registro profissional",
            description = "Localiza um tecnico pelo numero de registro profissional exato.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tecnico encontrado"),
            @ApiResponse(responseCode = "404", description = "Tecnico nao encontrado")
    })
    public ResponseEntity<TecnicoResposta> buscarPorRegistro(@RequestParam String registroProfissional) {
        return ResponseEntity.ok(tecnicoService.buscarPorRegistroProfissional(registroProfissional));
    }

    /**
     * Cadastra um novo tecnico na colecao MongoDB.
     *
     * @param requisicao dados validados do tecnico
     * @return resposta HTTP 201 com cabecalho {@code Location} e corpo do tecnico criado
     */
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Cadastrar tecnico", description = "Cria um novo tecnico na colecao MongoDB.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Tecnico cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "409", description = "Registro profissional ja cadastrado")
    })
    public ResponseEntity<TecnicoResposta> criar(@Valid @RequestBody TecnicoRequisicao requisicao) {
        TecnicoResposta criado = tecnicoService.criar(requisicao);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(localizacao).body(criado);
    }

    /**
     * Atualiza integralmente os dados de um tecnico existente.
     *
     * @param id         identificador do tecnico no MongoDB
     * @param requisicao dados atualizados do tecnico
     * @return tecnico atualizado
     */
    @PutMapping(value = "/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Atualizar tecnico", description = "Atualiza dados de um tecnico existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tecnico atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "404", description = "Tecnico nao encontrado"),
            @ApiResponse(responseCode = "409", description = "Registro profissional em uso por outro tecnico")
    })
    public ResponseEntity<TecnicoResposta> atualizar(
            @PathVariable String id,
            @Valid @RequestBody TecnicoRequisicao requisicao) {
        return ResponseEntity.ok(tecnicoService.atualizar(id, requisicao));
    }

    /**
     * Remove um tecnico pelo identificador.
     *
     * @param id identificador do tecnico no MongoDB
     * @return resposta HTTP 204 sem corpo
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Remover tecnico", description = "Remove um tecnico da colecao MongoDB.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Tecnico removido com sucesso"),
            @ApiResponse(responseCode = "404", description = "Tecnico nao encontrado")
    })
    public ResponseEntity<Void> remover(@PathVariable String id) {
        tecnicoService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
