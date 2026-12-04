package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.LaudoTecnico;
import br.ufg.inf.ordemsync.orm.LaudoTecnicoRepositorio;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.OrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.PrioridadeOS;
import br.ufg.inf.ordemsync.orm.StatusOrdemServico;
import br.ufg.inf.ordemsync.orm.Tecnico;
import br.ufg.inf.ordemsync.orm.TecnicoRepositorio;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Servico de regras de negocio para manutencao de ordens de servico e laudos tecnicos 1:1
 * no aplicativo desktop. Garante gravacao atomica da entidade e do {@link br.ufg.inf.ordemsync.orm.EventoOutbox}
 * dentro da mesma transacao SQLite.
 */
public class OrdemServicoDesktopService {

    /** Nome logico da entidade gravada na tabela de outbox. */
    public static final String ENTIDADE_ORDEM_SERVICO = "ORDEM_SERVICO";

    private final Database database;
    private final OrdemServicoRepositorio ordemRepositorio;
    private final LaudoTecnicoRepositorio laudoRepositorio;
    private final ClienteRepositorio clienteRepositorio;
    private final AtivoRepositorio ativoRepositorio;
    private final TecnicoRepositorio tecnicoRepositorio;
    private final OutboxRepositorio outboxRepositorio;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o servico com a instancia de banco transacional e todos os repositorios SQLite.
     *
     * @param database           gerenciador transacional SQLite
     * @param ordemRepositorio   repositorio de ordens de servico
     * @param laudoRepositorio   repositorio de laudos tecnicos 1:1
     * @param clienteRepositorio repositorio de clientes
     * @param ativoRepositorio   repositorio de ativos
     * @param tecnicoRepositorio repositorio de tecnicos
     * @param outboxRepositorio  repositorio de eventos outbox
     */
    public OrdemServicoDesktopService(
            Database database,
            OrdemServicoRepositorio ordemRepositorio,
            LaudoTecnicoRepositorio laudoRepositorio,
            ClienteRepositorio clienteRepositorio,
            AtivoRepositorio ativoRepositorio,
            TecnicoRepositorio tecnicoRepositorio,
            OutboxRepositorio outboxRepositorio) {
        this.database = database;
        this.ordemRepositorio = ordemRepositorio;
        this.laudoRepositorio = laudoRepositorio;
        this.clienteRepositorio = clienteRepositorio;
        this.ativoRepositorio = ativoRepositorio;
        this.tecnicoRepositorio = tecnicoRepositorio;
        this.outboxRepositorio = outboxRepositorio;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Lista ordens de servico aplicando filtros opcionais de status e trecho de protocolo ou titulo.
     *
     * @param statusFiltro    status desejado ou {@code null} para todos
     * @param termoProtocolo  trecho de protocolo ou titulo ou {@code null}
     * @return lista de ordens de servico ordenada da mais recente para a mais antiga
     */
    public List<OrdemServico> listar(StatusOrdemServico statusFiltro, String termoProtocolo) {
        return ordemRepositorio.buscarPorFiltro(statusFiltro, termoProtocolo);
    }

    /**
     * Busca uma ordem de servico pelo identificador no SQLite.
     *
     * @param id identificador da ordem
     * @return {@link Optional} com a ordem encontrada
     */
    public Optional<OrdemServico> buscarPorId(Integer id) {
        return ordemRepositorio.buscarPorId(id);
    }

    /**
     * Busca o laudo tecnico 1:1 vinculado a uma ordem de servico.
     *
     * @param idOrdem identificador da ordem de servico
     * @return {@link Optional} contendo o laudo, quando ja emitido
     */
    public Optional<LaudoTecnico> buscarLaudoPorOrdemId(Integer idOrdem) {
        if (idOrdem == null) {
            return Optional.empty();
        }
        return laudoRepositorio.buscarPorOrdemServicoId(idOrdem);
    }

    /**
     * Lista os clientes disponiveis para abertura de ordem de servico.
     *
     * @return lista de clientes ordenada por nome
     */
    public List<Cliente> listarClientesDisponiveis() {
        return clienteRepositorio.listarOrdenadosPorNome();
    }

    /**
     * Lista os ativos pertencentes a um cliente especifico.
     *
     * @param clienteId identificador do cliente
     * @return lista de ativos do cliente
     */
    public List<Ativo> listarAtivosPorCliente(Integer clienteId) {
        if (clienteId == null) {
            return List.of();
        }
        return ativoRepositorio.buscarPorClienteId(clienteId);
    }

    /**
     * Lista os tecnicos ativos disponiveis para atribuicao.
     *
     * @return lista de tecnicos ativos ordenada por nome
     */
    public List<Tecnico> listarTecnicosAtivos() {
        return tecnicoRepositorio.listarAtivos();
    }

    /**
     * Abre uma nova ordem de servico com protocolo unico gerado automaticamente e registra
     * o {@link br.ufg.inf.ordemsync.orm.EventoOutbox} de criacao de forma atomica na mesma transacao SQLite.
     *
     * @param ordem dados da nova ordem de servico
     * @return ordem de servico persistida com ID e protocolo preenchidos
     * @throws IllegalArgumentException caso campos obrigatorios ou relacionamentos sejam invalidos
     */
    public OrdemServico abrirOrdem(OrdemServico ordem) {
        validarCamposObrigatorios(ordem);
        normalizarCampos(ordem);

        Cliente cliente = validarClienteExistente(ordem.getCliente());
        Ativo ativo = validarAtivoDoCliente(ordem.getAtivo(), cliente);
        Tecnico tecnico = validarTecnicoOpcional(ordem.getTecnico());

        ordem.setCliente(cliente);
        ordem.setAtivo(ativo);
        ordem.setTecnico(tecnico);
        ordem.setStatus(StatusOrdemServico.ABERTA);
        if (ordem.getPrioridade() == null) {
            ordem.setPrioridade(PrioridadeOS.NORMAL);
        }
        String agora = Instant.now().toString();
        ordem.setAbertaEm(agora);
        ordem.setAtualizadaEm(agora);
        ordem.setConcluidaEm(null);

        return database.executarEmTransacao(() -> {
            OrdemServico salva = ordemRepositorio.criar(ordem);
            String payload = serializarPayloadOutbox(salva, null);
            outboxRepositorio.registrar(ENTIDADE_ORDEM_SERVICO, salva.getId(), OperacaoOutbox.CRIACAO, payload);
            return salva;
        });
    }

    /**
     * Atualiza uma ordem de servico existente, validando transicao de status pela maquina de estados
     * quando houver mudanca, e grava o {@link br.ufg.inf.ordemsync.orm.EventoOutbox} atomicamente.
     *
     * @param ordem ordem com ID e campos atualizados
     * @return ordem de servico atualizada
     * @throws IllegalArgumentException caso campos obrigatorios faltem ou a ordem nao exista
     * @throws IllegalStateException    caso a transicao de status solicitada seja invalida
     */
    public OrdemServico atualizarOrdem(OrdemServico ordem) {
        if (ordem == null || ordem.getId() == null) {
            throw new IllegalArgumentException("Selecione uma ordem de servico valida para atualizacao.");
        }
        validarCamposObrigatorios(ordem);
        normalizarCampos(ordem);

        OrdemServico atual = ordemRepositorio.buscarPorId(ordem.getId())
                .orElseThrow(() -> new IllegalArgumentException("Ordem de servico nao encontrada: ID " + ordem.getId()));

        Cliente cliente = validarClienteExistente(ordem.getCliente());
        Ativo ativo = validarAtivoDoCliente(ordem.getAtivo(), cliente);
        Tecnico tecnico = validarTecnicoOpcional(ordem.getTecnico());

        StatusOrdemServico statusDesejado = ordem.getStatus();
        if (statusDesejado != null && statusDesejado != atual.getStatus()) {
            atual.transicionarStatus(statusDesejado);
        } else {
            atual.setAtualizadaEm(Instant.now().toString());
        }

        atual.setCliente(cliente);
        atual.setAtivo(ativo);
        atual.setTecnico(tecnico);
        atual.setPrioridade(ordem.getPrioridade() != null ? ordem.getPrioridade() : PrioridadeOS.NORMAL);
        atual.setTitulo(ordem.getTitulo());
        atual.setProblemaRelatado(ordem.getProblemaRelatado());
        atual.setObservacoes(ordem.getObservacoes());
        atual.setValorEstimado(ordem.getValorEstimado() != null ? ordem.getValorEstimado() : 0.0);

        return database.executarEmTransacao(() -> {
            OrdemServico atualizada = ordemRepositorio.atualizar(atual);
            LaudoTecnico laudo = laudoRepositorio.buscarPorOrdemServicoId(atualizada.getId()).orElse(null);
            String payload = serializarPayloadOutbox(atualizada, laudo);
            outboxRepositorio.registrar(
                    ENTIDADE_ORDEM_SERVICO, atualizada.getId(), OperacaoOutbox.ATUALIZACAO, payload);
            return atualizada;
        });
    }

    /**
     * Realiza a transicao de status de uma ordem de servico respeitando a maquina de estados
     * e grava o evento de atualizacao atomicamente no outbox.
     *
     * @param idOrdem    identificador da ordem no SQLite
     * @param novoStatus novo status pretendido
     * @return ordem de servico apos a transicao
     * @throws IllegalArgumentException caso a ordem nao exista
     * @throws IllegalStateException    caso a transicao seja proibida
     */
    public OrdemServico transicionarStatus(Integer idOrdem, StatusOrdemServico novoStatus) {
        if (idOrdem == null) {
            throw new IllegalArgumentException("Informe o identificador da ordem de servico.");
        }
        OrdemServico ordem = ordemRepositorio.buscarPorId(idOrdem)
                .orElseThrow(() -> new IllegalArgumentException("Ordem de servico nao encontrada: ID " + idOrdem));

        ordem.transicionarStatus(novoStatus);

        return database.executarEmTransacao(() -> {
            OrdemServico atualizada = ordemRepositorio.atualizar(ordem);
            LaudoTecnico laudo = laudoRepositorio.buscarPorOrdemServicoId(atualizada.getId()).orElse(null);
            String payload = serializarPayloadOutbox(atualizada, laudo);
            outboxRepositorio.registrar(
                    ENTIDADE_ORDEM_SERVICO, atualizada.getId(), OperacaoOutbox.ATUALIZACAO, payload);
            return atualizada;
        });
    }

    /**
     * Cria ou atualiza o {@link LaudoTecnico} 1:1 vinculado a uma ordem de servico e grava
     * atomicamente o evento de atualizacao da OS contendo o laudo no outbox.
     *
     * @param idOrdem      identificador da ordem de servico
     * @param diagnostico  diagnostico tecnico obrigatorio
     * @param causaRaiz    causa raiz obrigatoria
     * @param solucao      solucao aplicada obrigatoria
     * @param garantiaDias prazo de garantia em dias (maior ou igual a zero)
     * @param observacoes  observacoes opcionais do laudo
     * @return laudo tecnico persistido
     * @throws IllegalArgumentException caso a ordem nao exista ou os campos obrigatorios do laudo sejam invalidos
     */
    public LaudoTecnico salvarLaudoTecnico(
            Integer idOrdem,
            String diagnostico,
            String causaRaiz,
            String solucao,
            int garantiaDias,
            String observacoes) {
        if (idOrdem == null) {
            throw new IllegalArgumentException("Selecione uma ordem de servico antes de emitir o laudo.");
        }
        if (diagnostico == null || diagnostico.isBlank()) {
            throw new IllegalArgumentException("O diagnostico tecnico e obrigatorio.");
        }
        if (causaRaiz == null || causaRaiz.isBlank()) {
            throw new IllegalArgumentException("A causa raiz e obrigatoria.");
        }
        if (solucao == null || solucao.isBlank()) {
            throw new IllegalArgumentException("A solucao aplicada e obrigatoria.");
        }
        if (garantiaDias < 0) {
            throw new IllegalArgumentException("A garantia em dias nao pode ser negativa.");
        }

        OrdemServico ordem = ordemRepositorio.buscarPorId(idOrdem)
                .orElseThrow(() -> new IllegalArgumentException("Ordem de servico nao encontrada: ID " + idOrdem));

        String agora = Instant.now().toString();
        return database.executarEmTransacao(() -> {
            Optional<LaudoTecnico> existenteOpt = laudoRepositorio.buscarPorOrdemServicoId(idOrdem);
            LaudoTecnico salvo;
            if (existenteOpt.isPresent()) {
                LaudoTecnico existente = existenteOpt.get();
                existente.setDiagnostico(diagnostico.trim());
                existente.setCausaRaiz(causaRaiz.trim());
                existente.setSolucao(solucao.trim());
                existente.setGarantiaDias(garantiaDias);
                existente.setObservacoes(observacoes == null ? "" : observacoes.trim());
                existente.setAtualizadoEm(agora);
                salvo = laudoRepositorio.atualizar(existente);
            } else {
                LaudoTecnico novo = new LaudoTecnico(
                        ordem,
                        diagnostico.trim(),
                        causaRaiz.trim(),
                        solucao.trim(),
                        garantiaDias,
                        observacoes == null ? "" : observacoes.trim());
                novo.setEmitidoEm(agora);
                novo.setAtualizadoEm(agora);
                salvo = laudoRepositorio.criar(novo);
            }

            ordem.setAtualizadaEm(agora);
            ordemRepositorio.atualizar(ordem);
            String payload = serializarPayloadOutbox(ordem, salvo);
            outboxRepositorio.registrar(ENTIDADE_ORDEM_SERVICO, ordem.getId(), OperacaoOutbox.ATUALIZACAO, payload);
            return salvo;
        });
    }

    /**
     * Remove uma ordem de servico (e eventual laudo 1:1) e registra a exclusao atomicamente no outbox.
     *
     * @param idOrdem identificador da ordem de servico
     * @throws IllegalArgumentException caso a ordem nao exista
     */
    public void removerOrdem(Integer idOrdem) {
        if (idOrdem == null) {
            throw new IllegalArgumentException("Selecione uma ordem de servico para exclusao.");
        }
        OrdemServico existente = ordemRepositorio.buscarPorId(idOrdem)
                .orElseThrow(() -> new IllegalArgumentException("Ordem de servico nao encontrada: ID " + idOrdem));

        database.executarEmTransacao(() -> {
            LaudoTecnico laudo = laudoRepositorio.buscarPorOrdemServicoId(idOrdem).orElse(null);
            laudoRepositorio.removerPorOrdemServicoId(idOrdem);
            ordemRepositorio.removerPorId(idOrdem);
            String payload = serializarPayloadOutbox(existente, laudo);
            outboxRepositorio.registrar(ENTIDADE_ORDEM_SERVICO, idOrdem, OperacaoOutbox.EXCLUSAO, payload);
            return null;
        });
    }

    /**
     * Retorna a quantidade atual de eventos pendentes na fila local de sincronizacao.
     *
     * @return total de eventos pendentes
     */
    public int contarEventosPendentes() {
        return outboxRepositorio.listarPendentes().size();
    }

    private void validarCamposObrigatorios(OrdemServico ordem) {
        if (ordem == null) {
            throw new IllegalArgumentException("Os dados da ordem de servico sao obrigatorios.");
        }
        if (ordem.getCliente() == null || ordem.getCliente().getId() == null) {
            throw new IllegalArgumentException("Selecione o cliente solicitante da ordem de servico.");
        }
        if (ordem.getAtivo() == null || ordem.getAtivo().getId() == null) {
            throw new IllegalArgumentException("Selecione o ativo vinculado a ordem de servico.");
        }
        if (ordem.getTitulo() == null || ordem.getTitulo().isBlank()) {
            throw new IllegalArgumentException("O titulo da ordem de servico e obrigatorio.");
        }
        if (ordem.getProblemaRelatado() == null || ordem.getProblemaRelatado().isBlank()) {
            throw new IllegalArgumentException("Descreva o problema relatado pelo cliente.");
        }
        if (ordem.getValorEstimado() != null && ordem.getValorEstimado() < 0) {
            throw new IllegalArgumentException("O valor estimado nao pode ser negativo.");
        }
    }

    private void normalizarCampos(OrdemServico ordem) {
        ordem.setTitulo(ordem.getTitulo().trim());
        ordem.setProblemaRelatado(ordem.getProblemaRelatado().trim());
        ordem.setObservacoes(ordem.getObservacoes() == null ? "" : ordem.getObservacoes().trim());
        if (ordem.getValorEstimado() == null) {
            ordem.setValorEstimado(0.0);
        }
    }

    private Cliente validarClienteExistente(Cliente cliente) {
        return clienteRepositorio.buscarPorId(cliente.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cliente nao encontrado no SQLite: ID " + cliente.getId()));
    }

    private Ativo validarAtivoDoCliente(Ativo ativo, Cliente cliente) {
        Ativo ativoPersistido = ativoRepositorio.buscarPorId(ativo.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Ativo nao encontrado no SQLite: ID " + ativo.getId()));
        if (ativoPersistido.getCliente() == null
                || !cliente.getId().equals(ativoPersistido.getCliente().getId())) {
            throw new IllegalArgumentException("O ativo selecionado nao pertence ao cliente informado.");
        }
        return ativoPersistido;
    }

    private Tecnico validarTecnicoOpcional(Tecnico tecnico) {
        if (tecnico == null || tecnico.getId() == null) {
            return null;
        }
        return tecnicoRepositorio.buscarPorId(tecnico.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tecnico nao encontrado no SQLite: ID " + tecnico.getId()));
    }

    private String serializarPayloadOutbox(OrdemServico ordem, LaudoTecnico laudo) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", ordem.getId());
        payload.put("protocolo", ordem.getProtocolo());
        payload.put("status", ordem.getStatus() != null ? ordem.getStatus().name() : StatusOrdemServico.ABERTA.name());
        payload.put("prioridade",
                ordem.getPrioridade() != null ? ordem.getPrioridade().name() : PrioridadeOS.NORMAL.name());
        payload.put("titulo", ordem.getTitulo());
        payload.put("problemaRelatado", ordem.getProblemaRelatado());
        payload.put("observacoes", ordem.getObservacoes());
        payload.put("valorEstimado", ordem.getValorEstimado());
        payload.put("abertaEm", ordem.getAbertaEm());
        payload.put("atualizadaEm", ordem.getAtualizadaEm());
        payload.put("concluidaEm", ordem.getConcluidaEm());
        payload.put("cliente", ordem.getCliente());
        payload.put("ativo", ordem.getAtivo());
        payload.put("tecnico", ordem.getTecnico());
        if (laudo != null) {
            Map<String, Object> laudoMapa = new LinkedHashMap<>();
            laudoMapa.put("id", laudo.getId());
            laudoMapa.put("diagnostico", laudo.getDiagnostico());
            laudoMapa.put("causaRaiz", laudo.getCausaRaiz());
            laudoMapa.put("solucao", laudo.getSolucao());
            laudoMapa.put("garantiaDias", laudo.getGarantiaDias());
            laudoMapa.put("observacoes", laudo.getObservacoes());
            laudoMapa.put("emitidoEm", laudo.getEmitidoEm());
            laudoMapa.put("atualizadoEm", laudo.getAtualizadoEm());
            payload.put("laudoTecnico", laudoMapa);
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Nao foi possivel serializar ordem de servico para o outbox", e);
        }
    }
}
