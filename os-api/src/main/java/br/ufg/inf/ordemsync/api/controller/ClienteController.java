package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.ClienteRequisicao;
import br.ufg.inf.ordemsync.api.dto.ClienteResposta;
import br.ufg.inf.ordemsync.api.servico.ClienteService;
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
 * Controlador REST para gestao de clientes sob {@code /api/v1/clientes},
 * suportando negociacao de conteudo em JSON e XML.
 */
@RestController
@RequestMapping(
        value = "/api/v1/clientes",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Clientes", description = "Operacoes de cadastro, consulta, atualizacao e exclusao de clientes")
public class ClienteController {

    private final ClienteService clienteService;

    /**
     * Inicializa o controlador com o servico de clientes.
     *
     * @param clienteService servico de regras de negocio de clientes
     */
    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    /**
     * Lista todos os clientes cadastrados, com filtro opcional por trecho do nome.
     *
     * @param nome trecho opcional do nome para pesquisa
     * @return lista de clientes em JSON ou XML
     */
    @GetMapping
    @Operation(summary = "Listar clientes", description = "Retorna clientes ordenados por nome, com filtro opcional.")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public ResponseEntity<List<ClienteResposta>> listar(@RequestParam(required = false) String nome) {
        return ResponseEntity.ok(clienteService.listar(nome));
    }

    /**
     * Consulta um cliente especifico pelo identificador do MongoDB.
     *
     * @param id identificador do cliente
     * @return dados do cliente encontrado
     */
    @GetMapping("/{id}")
    @Operation(summary = "Buscar cliente por ID", description = "Retorna os detalhes de um cliente pelo ID no MongoDB.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente encontrado"),
            @ApiResponse(responseCode = "404", description = "Cliente nao encontrado")
    })
    public ResponseEntity<ClienteResposta> buscarPorId(@PathVariable String id) {
        return ResponseEntity.ok(clienteService.buscarPorId(id));
    }

    /**
     * Consulta um cliente pelo numero do documento (CPF ou CNPJ).
     *
     * @param documento CPF ou CNPJ do cliente
     * @return dados do cliente encontrado
     */
    @GetMapping("/por-documento")
    @Operation(summary = "Buscar cliente por documento", description = "Localiza um cliente pelo CPF ou CNPJ exato.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente encontrado"),
            @ApiResponse(responseCode = "404", description = "Cliente nao encontrado")
    })
    public ResponseEntity<ClienteResposta> buscarPorDocumento(@RequestParam String documento) {
        return ResponseEntity.ok(clienteService.buscarPorDocumento(documento));
    }

    /**
     * Cadastra um novo cliente na base MongoDB.
     *
     * @param requisicao dados validados do cliente
     * @return resposta HTTP 201 com cabecalho {@code Location} e corpo do cliente criado
     */
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Cadastrar cliente", description = "Cria um novo cliente na colecao MongoDB.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "409", description = "Documento ja cadastrado")
    })
    public ResponseEntity<ClienteResposta> criar(@Valid @RequestBody ClienteRequisicao requisicao) {
        ClienteResposta criado = clienteService.criar(requisicao);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(localizacao).body(criado);
    }

    /**
     * Atualiza os dados de um cliente existente.
     *
     * @param id         identificador do cliente no MongoDB
     * @param requisicao novos dados do cliente
     * @return cliente atualizado
     */
    @PutMapping(value = "/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Atualizar cliente", description = "Atualiza integralmente os dados de um cliente existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "404", description = "Cliente nao encontrado"),
            @ApiResponse(responseCode = "409", description = "Documento em uso por outro cliente")
    })
    public ResponseEntity<ClienteResposta> atualizar(
            @PathVariable String id,
            @Valid @RequestBody ClienteRequisicao requisicao) {
        return ResponseEntity.ok(clienteService.atualizar(id, requisicao));
    }

    /**
     * Remove um cliente pelo identificador.
     *
     * @param id identificador do cliente no MongoDB
     * @return resposta HTTP 204 sem corpo
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Remover cliente", description = "Remove um cliente da colecao MongoDB.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cliente removido com sucesso"),
            @ApiResponse(responseCode = "404", description = "Cliente nao encontrado")
    })
    public ResponseEntity<Void> remover(@PathVariable String id) {
        clienteService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
