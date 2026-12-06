package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.RegistroSincronizacaoRequisicao;
import br.ufg.inf.ordemsync.api.dto.RegistroSincronizacaoResposta;
import br.ufg.inf.ordemsync.api.servico.RegistroSincronizacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST de telemetria da sincronizacao bidirecional entre ORM e ODM sob
 * {@code /api/v1/sincronizacoes}, alimentado pelo {@code os-integrador} e consumido
 * pelo monitor ao vivo do portal web.
 */
@RestController
@RequestMapping(
        value = "/api/v1/sincronizacoes",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Sincronizacoes",
        description = "Telemetria de eventos sincronizados entre SQLite (ORM) e MongoDB (ODM) via Redis Pub/Sub")
public class SincronizacaoController {

    private final RegistroSincronizacaoService sincronizacaoService;

    /**
     * Inicializa o controlador com o servico de telemetria de sincronizacao.
     *
     * @param sincronizacaoService servico de persistencia e consulta de telemetria
     */
    public SincronizacaoController(RegistroSincronizacaoService sincronizacaoService) {
        this.sincronizacaoService = sincronizacaoService;
    }

    /**
     * Lista os registros mais recentes de telemetria de sincronizacao com filtros opcionais.
     *
     * @param direcao  direcao opcional ({@code ORM_PARA_ODM} ou {@code ODM_PARA_ORM})
     * @param entidade entidade opcional (ex.: {@code ORDEM_SERVICO})
     * @return lista de eventos de sincronizacao em JSON ou XML
     */
    @GetMapping
    @Operation(summary = "Listar registros de sincronizacao",
            description = "Retorna o historico recente de eventos ORM <-> ODM com idSql, idMongo, hash anti-loop e latencia.")
    @ApiResponse(responseCode = "200", description = "Registros retornados com sucesso")
    public ResponseEntity<List<RegistroSincronizacaoResposta>> listar(
            @RequestParam(required = false) String direcao,
            @RequestParam(required = false) String entidade) {
        return ResponseEntity.ok(sincronizacaoService.listar(direcao, entidade));
    }

    /**
     * Registra um novo evento de telemetria enviado pelo {@code os-integrador}.
     *
     * @param requisicao payload validado contendo direcao, IDs correlacionados, hash e latencia em ms
     * @return resposta HTTP 201 com cabecalho {@code Location} e corpo persistido
     */
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Registrar evento de sincronizacao",
            description = "Persiste telemetria de sincronizacao (direcao, idSql, idMongo, hash SHA-256 e latenciaMs).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Registro de telemetria gravado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos")
    })
    public ResponseEntity<RegistroSincronizacaoResposta> registrar(
            @Valid @RequestBody RegistroSincronizacaoRequisicao requisicao) {
        RegistroSincronizacaoResposta salvo = sincronizacaoService.registrar(requisicao);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(salvo.id())
                .toUri();
        return ResponseEntity.created(localizacao).body(salvo);
    }
}
