package br.ufg.inf.ordemsync.api.controller;

import br.ufg.inf.ordemsync.api.dto.AprovacaoClienteRequisicao;
import br.ufg.inf.ordemsync.api.dto.AtualizarFichaTecnicaRequisicao;
import br.ufg.inf.ordemsync.api.dto.AtualizarItensOSRequisicao;
import br.ufg.inf.ordemsync.api.dto.AtualizarStatusOSRequisicao;
import br.ufg.inf.ordemsync.api.dto.MetricasOrdensResposta;
import br.ufg.inf.ordemsync.api.dto.OrdemServicoRequisicao;
import br.ufg.inf.ordemsync.api.dto.OrdemServicoResposta;
import br.ufg.inf.ordemsync.api.modelo.RevisaoOrcamento;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import br.ufg.inf.ordemsync.api.servico.MetricasOrdensService;
import br.ufg.inf.ordemsync.api.servico.OrdemServicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
 * Controlador REST para gestao de ordens de servico sob {@code /api/v1/ordens-servico},
 * com suporte a negociacao de conteudo JSON e XML, consulta por protocolo e atualizacoes
 * parciais de ficha tecnica polimorfica e transicao de status.
 */
@RestController
@RequestMapping(
        value = "/api/v1/ordens-servico",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Ordens de Servico",
        description = "CRUD completo de ordens de servico, consulta por protocolo, ficha tecnica polimorfica e maquina de estados")
public class OrdemServicoController {

    private final OrdemServicoService ordemServicoService;
    private final MetricasOrdensService metricasOrdensService;

    /**
     * Inicializa o controlador com os servicos de ordens de servico e metricas agregadas.
     *
     * @param ordemServicoService   servico de regras de negocio de OS
     * @param metricasOrdensService servico de agregacao MongoDB para indicadores gerenciais
     */
    public OrdemServicoController(
            OrdemServicoService ordemServicoService,
            MetricasOrdensService metricasOrdensService) {
        this.ordemServicoService = ordemServicoService;
        this.metricasOrdensService = metricasOrdensService;
    }

    /**
     * Lista ordens de servico com filtros opcionais por status, categoria e protocolo/titulo.
     *
     * @param status    status opcional da OS
     * @param categoria codigo opcional da categoria
     * @param protocolo trecho opcional do protocolo ou titulo
     * @return lista de ordens de servico em JSON ou XML
     */
    @GetMapping
    @Operation(summary = "Listar ordens de servico",
            description = "Retorna ordens de servico com filtros opcionais por status, categoria e protocolo.")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public ResponseEntity<List<OrdemServicoResposta>> listar(
            @RequestParam(required = false) StatusOrdemServico status,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String protocolo) {
        return ResponseEntity.ok(ordemServicoService.listar(status, categoria, protocolo));
    }

    /**
     * Retorna indicadores agregados das ordens de servico calculados via Aggregation Pipeline
     * no MongoDB (totais por status, faturamento previsto, faturamento concluido e taxa de aprovacao).
     *
     * @return metricas gerenciais consolidadas em JSON ou XML
     */
    @GetMapping("/metricas")
    @Operation(summary = "Obter metricas agregadas das OS",
            description = "Executa Aggregation Pipeline no MongoDB retornando totais por status, faturamento previsto e taxa de aprovacao.")
    @ApiResponse(responseCode = "200", description = "Metricas calculadas com sucesso")
    public ResponseEntity<MetricasOrdensResposta> obterMetricas() {
        return ResponseEntity.ok(metricasOrdensService.calcularMetricas());
    }

    /**
     * Consulta uma ordem de servico pelo ObjectId no MongoDB.
     *
     * @param id identificador da ordem
     * @return ordem de servico encontrada
     */
    @GetMapping("/{id}")
    @Operation(summary = "Buscar ordem por ID",
            description = "Retorna os detalhes completos de uma ordem de servico, migrando documentos v1 para v2 automaticamente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ordem de servico encontrada"),
            @ApiResponse(responseCode = "404", description = "Ordem de servico nao encontrada")
    })
    public ResponseEntity<OrdemServicoResposta> buscarPorId(@PathVariable String id) {
        return ResponseEntity.ok(ordemServicoService.buscarPorId(id));
    }

    /**
     * Consulta uma ordem de servico pelo seu protocolo unico (ex.: {@code OS-2026-0001}).
     *
     * @param codigo codigo de protocolo
     * @return ordem de servico encontrada
     */
    @GetMapping("/protocolo/{codigo}")
    @Operation(summary = "Buscar ordem por protocolo",
            description = "Localiza uma ordem de servico pelo codigo de protocolo unico no formato OS-2026-NNNN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ordem de servico encontrada"),
            @ApiResponse(responseCode = "404", description = "Protocolo nao encontrado")
    })
    public ResponseEntity<OrdemServicoResposta> buscarPorProtocolo(@PathVariable String codigo) {
        return ResponseEntity.ok(ordemServicoService.buscarPorProtocolo(codigo));
    }

    /**
     * Cadastra uma nova ordem de servico no MongoDB.
     *
     * @param requisicao dados validados da ordem
     * @return resposta HTTP 201 com cabecalho {@code Location} e corpo da ordem criada
     */
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Abrir ordem de servico",
            description = "Cria uma nova ordem de servico na versao de schema 2 com Extended References e ficha tecnica.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ordem de servico criada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "404", description = "Cliente, ativo ou tecnico nao encontrado"),
            @ApiResponse(responseCode = "409", description = "Protocolo ja cadastrado")
    })
    public ResponseEntity<OrdemServicoResposta> criar(@Valid @RequestBody OrdemServicoRequisicao requisicao) {
        OrdemServicoResposta criada = ordemServicoService.criar(requisicao);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criada.id())
                .toUri();
        return ResponseEntity.created(localizacao).body(criada);
    }

    /**
     * Atualiza integralmente os dados de uma ordem de servico existente.
     *
     * @param id         identificador da ordem no MongoDB
     * @param requisicao dados atualizados da ordem
     * @return ordem de servico atualizada
     */
    @PutMapping(value = "/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Atualizar ordem de servico",
            description = "Atualiza dados gerais, referencias, ficha tecnica e laudo embutido de uma ordem existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ordem atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "404", description = "Ordem ou referencia nao encontrada"),
            @ApiResponse(responseCode = "409", description = "Conflito de protocolo")
    })
    public ResponseEntity<OrdemServicoResposta> atualizar(
            @PathVariable String id,
            @Valid @RequestBody OrdemServicoRequisicao requisicao) {
        return ResponseEntity.ok(ordemServicoService.atualizar(id, requisicao));
    }

    /**
     * Atualiza parcialmente a ficha tecnica polimorfica de uma ordem de servico.
     *
     * @param id         identificador da ordem no MongoDB
     * @param requisicao nova ficha tecnica polimorfica validada
     * @return ordem de servico com a ficha atualizada
     */
    @PatchMapping(
            value = "/{id}/ficha-tecnica",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Atualizar ficha tecnica da OS",
            description = "Substitui a ficha tecnica polimorfica embutida na OS e registra evento na linha do tempo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ficha tecnica atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Ficha tecnica invalida"),
            @ApiResponse(responseCode = "404", description = "Ordem de servico nao encontrada")
    })
    public ResponseEntity<OrdemServicoResposta> atualizarFichaTecnica(
            @PathVariable String id,
            @Valid @RequestBody AtualizarFichaTecnicaRequisicao requisicao) {
        return ResponseEntity.ok(ordemServicoService.atualizarFichaTecnica(id, requisicao));
    }

    /**
     * Transiciona o status de uma ordem de servico validando a maquina de estados.
     *
     * @param id         identificador da ordem no MongoDB
     * @param requisicao novo status e observacao opcional
     * @return ordem de servico apos a mudanca de status
     */
    @PatchMapping(
            value = "/{id}/status",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Transicionar status da OS",
            description = "Valida a maquina de estados, atualiza o status da OS e registra o evento em linhaDoTempo[].")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status alterado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "404", description = "Ordem de servico nao encontrada"),
            @ApiResponse(responseCode = "409", description = "Transicao de status proibida pela maquina de estados")
    })
    public ResponseEntity<OrdemServicoResposta> atualizarStatus(
            @PathVariable String id,
            @Valid @RequestBody AtualizarStatusOSRequisicao requisicao) {
        return ResponseEntity.ok(ordemServicoService.atualizarStatus(id, requisicao));
    }

    /**
     * Registra a aprovacao do orcamento ou solicitacao de revisao pelo cliente, atualiza a
     * {@code linhaDoTempo[]} e publica evento reverso ODM para ORM no canal Redis
     * {@code ordemsync:os:odm-para-orm}.
     *
     * @param id         identificador da ordem no MongoDB
     * @param requisicao decisao do cliente e comentario opcional
     * @return ordem de servico atualizada com status transitado e aprovacao registrada
     */
    @PatchMapping(
            value = "/{id}/aprovacao-cliente",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Registrar aprovacao ou revisao do cliente",
            description = "Grava AprovacaoCliente, registra na linhaDoTempo[], transiciona o status e publica evento reverso no Redis.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Decisao do cliente registrada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados invalidos"),
            @ApiResponse(responseCode = "404", description = "Ordem de servico nao encontrada"),
            @ApiResponse(responseCode = "409", description = "Ordem nao esta aguardando aprovacao do cliente")
    })
    public ResponseEntity<OrdemServicoResposta> registrarAprovacaoCliente(
            @PathVariable String id,
            @Valid @RequestBody AprovacaoClienteRequisicao requisicao) {
        return ResponseEntity.ok(ordemServicoService.registrarAprovacaoCliente(id, requisicao));
    }

    /**
     * Atualiza a lista de itens N:M (pecas e servicos) do orcamento de uma ordem de servico,
     * recalculando totais pre-computados e gravando um novo snapshot imutavel em {@code historicoRevisoes[]}.
     *
     * @param id         identificador da ordem no MongoDB
     * @param requisicao lista de itens validada e metadados da revisao
     * @return ordem de servico atualizada em JSON ou XML
     */
    @PutMapping(
            value = "/{id}/itens",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    @Operation(summary = "Atualizar itens e orcamento da OS",
            description = "Substitui itens N:M embutidos, recalcula valorTotalPecas/Servicos/Geral e grava novo snapshot imutavel.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Itens atualizados e revisao gravada"),
            @ApiResponse(responseCode = "400", description = "Dados de itens invalidos"),
            @ApiResponse(responseCode = "404", description = "Ordem de servico nao encontrada")
    })
    public ResponseEntity<OrdemServicoResposta> atualizarItens(
            @PathVariable String id,
            @Valid @RequestBody AtualizarItensOSRequisicao requisicao) {
        return ResponseEntity.ok(ordemServicoService.atualizarItens(id, requisicao));
    }

    /**
     * Retorna o historico imutavel de revisoes de orcamento ({@code v1}, {@code v2}, {@code v3}...)
     * de uma ordem de servico em JSON ou XML conforme o cabecalho {@code Accept}.
     *
     * @param id identificador da ordem no MongoDB
     * @return lista ordenada de snapshots imutaveis
     */
    @GetMapping("/{id}/revisoes")
    @Operation(summary = "Listar historico de revisoes de orcamento",
            description = "Retorna os snapshots imutaveis (v1, v2, v3...) de orcamento da OS em JSON ou XML.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historico de revisoes retornado com sucesso"),
            @ApiResponse(responseCode = "404", description = "Ordem de servico nao encontrada")
    })
    public ResponseEntity<List<RevisaoOrcamento>> listarRevisoes(@PathVariable String id) {
        return ResponseEntity.ok(ordemServicoService.listarRevisoes(id));
    }

    /**
     * Remove uma ordem de servico pelo identificador no MongoDB.
     *
     * @param id identificador da ordem
     * @return resposta HTTP 204 sem corpo
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Remover ordem de servico",
            description = "Exclui uma ordem de servico da colecao MongoDB.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Ordem removida com sucesso"),
            @ApiResponse(responseCode = "404", description = "Ordem nao encontrada")
    })
    public ResponseEntity<Void> remover(@PathVariable String id) {
        ordemServicoService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
