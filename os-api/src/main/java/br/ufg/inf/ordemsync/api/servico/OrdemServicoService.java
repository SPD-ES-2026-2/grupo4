package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.AtualizarFichaTecnicaRequisicao;
import br.ufg.inf.ordemsync.api.dto.AtualizarStatusOSRequisicao;
import br.ufg.inf.ordemsync.api.dto.OrdemServicoRequisicao;
import br.ufg.inf.ordemsync.api.dto.OrdemServicoResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.RecursoNaoEncontradoException;
import br.ufg.inf.ordemsync.api.modelo.AtivoDocumento;
import br.ufg.inf.ordemsync.api.modelo.AtivoResumo;
import br.ufg.inf.ordemsync.api.modelo.ClienteDocumento;
import br.ufg.inf.ordemsync.api.modelo.ClienteResumo;
import br.ufg.inf.ordemsync.api.modelo.EventoLinhaTempo;
import br.ufg.inf.ordemsync.api.modelo.FichaTecnicaBase;
import br.ufg.inf.ordemsync.api.modelo.LaudoTecnicoEmbutido;
import br.ufg.inf.ordemsync.api.modelo.MigradorSchemaOS;
import br.ufg.inf.ordemsync.api.modelo.OrdemServicoDocumento;
import br.ufg.inf.ordemsync.api.modelo.PrioridadeOS;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import br.ufg.inf.ordemsync.api.modelo.TecnicoDocumento;
import br.ufg.inf.ordemsync.api.modelo.TecnicoResumo;
import br.ufg.inf.ordemsync.api.repositorio.AtivoMongoRepository;
import br.ufg.inf.ordemsync.api.repositorio.ClienteMongoRepository;
import br.ufg.inf.ordemsync.api.repositorio.OrdemServicoMongoRepository;
import br.ufg.inf.ordemsync.api.repositorio.TecnicoMongoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Camada de regras de negocio para manutencao de {@link OrdemServicoDocumento} no MongoDB,
 * montando Extended References, aplicando {@link MigradorSchemaOS} na leitura,
 * validando transicoes de estado e registrando eventos em {@code linhaDoTempo[]}.
 */
@Service
public class OrdemServicoService {

    private final OrdemServicoMongoRepository ordemRepositorio;
    private final ClienteMongoRepository clienteRepositorio;
    private final AtivoMongoRepository ativoRepositorio;
    private final TecnicoMongoRepository tecnicoRepositorio;
    private final MigradorSchemaOS migradorSchemaOS;

    /**
     * Inicializa o servico de ordens de servico com os repositorios MongoDB e o migrador de schema.
     *
     * @param ordemRepositorio   repositorio da colecao {@code ordens_servico}
     * @param clienteRepositorio repositorio da colecao {@code clientes}
     * @param ativoRepositorio   repositorio da colecao {@code ativos}
     * @param tecnicoRepositorio repositorio da colecao {@code tecnicos}
     * @param migradorSchemaOS   componente de migracao automatica de documentos v1 para v2
     */
    public OrdemServicoService(
            OrdemServicoMongoRepository ordemRepositorio,
            ClienteMongoRepository clienteRepositorio,
            AtivoMongoRepository ativoRepositorio,
            TecnicoMongoRepository tecnicoRepositorio,
            MigradorSchemaOS migradorSchemaOS) {
        this.ordemRepositorio = ordemRepositorio;
        this.clienteRepositorio = clienteRepositorio;
        this.ativoRepositorio = ativoRepositorio;
        this.tecnicoRepositorio = tecnicoRepositorio;
        this.migradorSchemaOS = migradorSchemaOS;
    }

    /**
     * Lista ordens de servico com filtros opcionais por status, categoria e protocolo/titulo,
     * migrando automaticamente qualquer documento legado v1 encontrado na leitura.
     *
     * @param status    status opcional da ordem
     * @param categoria codigo opcional da categoria
     * @param protocolo trecho opcional do protocolo ou titulo
     * @return lista de ordens de servico normalizadas na versao 2
     */
    public List<OrdemServicoResposta> listar(StatusOrdemServico status, String categoria, String protocolo) {
        List<OrdemServicoDocumento> documentos;
        if (status != null) {
            documentos = ordemRepositorio.findByStatusOrderByAbertaEmDesc(status);
        } else if (categoria != null && !categoria.isBlank()) {
            documentos = ordemRepositorio.findByCategoriaOrderByAbertaEmDesc(
                    categoria.trim().toUpperCase(Locale.ROOT));
        } else {
            documentos = ordemRepositorio.findAllByOrderByAbertaEmDesc();
        }

        return documentos.stream()
                .map(migradorSchemaOS::migrarSeNecessario)
                .filter(doc -> categoria == null || categoria.isBlank()
                        || categoria.trim().equalsIgnoreCase(doc.getCategoria()))
                .filter(doc -> protocolo == null || protocolo.isBlank()
                        || contemTermo(doc.getProtocolo(), protocolo)
                        || contemTermo(doc.getTitulo(), protocolo))
                .map(OrdemServicoResposta::deDocumento)
                .toList();
    }

    /**
     * Busca uma ordem de servico pelo ObjectId no MongoDB aplicando migracao v1 para v2 se necessario.
     *
     * @param id identificador do documento no MongoDB
     * @return ordem de servico encontrada
     * @throws RecursoNaoEncontradoException caso a ordem nao exista
     */
    public OrdemServicoResposta buscarPorId(String id) {
        OrdemServicoDocumento documento = ordemRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ordem de servico nao encontrada com ID: " + id));
        return OrdemServicoResposta.deDocumento(migradorSchemaOS.migrarSeNecessario(documento));
    }

    /**
     * Busca uma ordem de servico pelo codigo de protocolo unico (ex.: {@code OS-2026-0001}).
     *
     * @param codigo codigo de protocolo da ordem
     * @return ordem de servico encontrada
     * @throws RecursoNaoEncontradoException caso nenhuma ordem possua o protocolo informado
     */
    public OrdemServicoResposta buscarPorProtocolo(String codigo) {
        String protocoloNormalizado = codigo.trim().toUpperCase(Locale.ROOT);
        OrdemServicoDocumento documento = ordemRepositorio.findByProtocolo(protocoloNormalizado)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ordem de servico nao encontrada com protocolo: " + protocoloNormalizado));
        return OrdemServicoResposta.deDocumento(migradorSchemaOS.migrarSeNecessario(documento));
    }

    /**
     * Cria uma nova ordem de servico na colecao {@code ordens_servico} na versao de schema 2,
     * montando Extended References de cliente, ativo e tecnico, gerando protocolo sequencial
     * quando omitido e inicializando {@code linhaDoTempo[]}.
     *
     * @param requisicao dados validados da ordem de servico
     * @return ordem de servico criada
     * @throws RecursoNaoEncontradoException caso cliente, ativo ou tecnico referenciados por ID nao existam
     * @throws ConflitoNegocioException      caso o protocolo informado ja esteja cadastrado
     */
    public OrdemServicoResposta criar(OrdemServicoRequisicao requisicao) {
        ClienteResumo clienteResumo = resolverClienteResumo(requisicao);
        AtivoResolvido ativoResolvido = resolverAtivoResumo(requisicao);
        TecnicoResumo tecnicoResumo = resolverTecnicoResumo(requisicao);

        String protocolo = (requisicao.protocolo() != null && !requisicao.protocolo().isBlank())
                ? requisicao.protocolo().trim().toUpperCase(Locale.ROOT)
                : gerarProximoProtocolo();

        if (ordemRepositorio.existsByProtocolo(protocolo)) {
            throw new ConflitoNegocioException(
                    "Ja existe uma ordem de servico cadastrada com o protocolo: " + protocolo);
        }

        Instant agora = Instant.now();
        StatusOrdemServico statusInicial = requisicao.status() != null
                ? requisicao.status()
                : StatusOrdemServico.ABERTA;
        PrioridadeOS prioridadeInicial = requisicao.prioridade() != null
                ? requisicao.prioridade()
                : PrioridadeOS.NORMAL;
        FichaTecnicaBase ficha = requisicao.fichaTecnica() != null
                ? requisicao.fichaTecnica()
                : ativoResolvido.fichaPadrao();

        String categoria = resolverCategoria(requisicao.categoria(), ativoResolvido.resumo(), ficha);

        OrdemServicoDocumento documento = new OrdemServicoDocumento();
        documento.setIdSql(requisicao.idSql());
        documento.setProtocolo(protocolo);
        documento.setStatus(statusInicial);
        documento.setPrioridade(prioridadeInicial);
        documento.setCategoria(categoria);
        documento.setTitulo(requisicao.titulo().trim());
        documento.setProblemaRelatado(requisicao.problemaRelatado().trim());
        documento.setObservacoes(normalizarOpcional(requisicao.observacoes()));
        documento.setValorEstimado(requisicao.valorEstimado() != null ? requisicao.valorEstimado() : BigDecimal.ZERO);
        documento.setCliente(clienteResumo);
        documento.setAtivo(ativoResolvido.resumo());
        documento.setTecnico(tecnicoResumo);
        documento.setFichaTecnica(ficha);
        documento.setLaudoTecnico(normalizarLaudo(requisicao.laudoTecnico(), agora));
        documento.setVersaoSchema(OrdemServicoDocumento.VERSAO_SCHEMA_ATUAL);
        documento.setAbertaEm(agora);
        documento.setAtualizadaEm(agora);
        if (statusInicial == StatusOrdemServico.CONCLUIDA) {
            documento.setConcluidaEm(agora);
        }

        documento.adicionarEventoLinhaTempo(new EventoLinhaTempo(
                agora,
                "ABERTURA",
                null,
                statusInicial.name(),
                "Ordem de servico aberta sob o protocolo " + protocolo + ".",
                requisicao.idSql() != null ? "SincronizadorDesktop" : "PortalWeb"));

        if (documento.getLaudoTecnico() != null) {
            documento.adicionarEventoLinhaTempo(new EventoLinhaTempo(
                    agora,
                    "LAUDO_EMITIDO",
                    statusInicial.name(),
                    statusInicial.name(),
                    "Laudo tecnico 1:1 registrado na ordem de servico.",
                    requisicao.idSql() != null ? "SincronizadorDesktop" : "PortalWeb"));
        }

        OrdemServicoDocumento salvo = ordemRepositorio.save(documento);
        return OrdemServicoResposta.deDocumento(salvo);
    }

    /**
     * Atualiza uma ordem de servico existente, mantendo historico na linha do tempo e schema v2.
     *
     * @param id         identificador da ordem no MongoDB
     * @param requisicao dados atualizados
     * @return ordem de servico atualizada
     * @throws RecursoNaoEncontradoException caso a ordem ou referencias por ID nao existam
     * @throws ConflitoNegocioException      caso o protocolo conflite com outra ordem
     */
    public OrdemServicoResposta atualizar(String id, OrdemServicoRequisicao requisicao) {
        OrdemServicoDocumento existente = ordemRepositorio.findById(id)
                .map(migradorSchemaOS::migrarSeNecessario)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ordem de servico nao encontrada com ID: " + id));

        if (requisicao.protocolo() != null && !requisicao.protocolo().isBlank()) {
            String novoProtocolo = requisicao.protocolo().trim().toUpperCase(Locale.ROOT);
            Optional<OrdemServicoDocumento> porProtocolo = ordemRepositorio.findByProtocolo(novoProtocolo);
            if (porProtocolo.isPresent() && !porProtocolo.get().getId().equals(id)) {
                throw new ConflitoNegocioException(
                        "Outra ordem de servico ja utiliza o protocolo: " + novoProtocolo);
            }
            existente.setProtocolo(novoProtocolo);
        }

        if (requisicao.idSql() != null) {
            existente.setIdSql(requisicao.idSql());
        }
        if ((requisicao.clienteId() != null && !requisicao.clienteId().isBlank()) || requisicao.cliente() != null) {
            existente.setCliente(resolverClienteResumo(requisicao));
        }
        if ((requisicao.ativoId() != null && !requisicao.ativoId().isBlank()) || requisicao.ativo() != null) {
            AtivoResolvido ativoResolvido = resolverAtivoResumo(requisicao);
            existente.setAtivo(ativoResolvido.resumo());
        }
        if ((requisicao.tecnicoId() != null && !requisicao.tecnicoId().isBlank()) || requisicao.tecnico() != null) {
            existente.setTecnico(resolverTecnicoResumo(requisicao));
        }

        Instant agora = Instant.now();
        if (requisicao.status() != null && requisicao.status() != existente.getStatus()) {
            StatusOrdemServico anterior = existente.getStatus();
            existente.setStatus(requisicao.status());
            if (requisicao.status() == StatusOrdemServico.CONCLUIDA && existente.getConcluidaEm() == null) {
                existente.setConcluidaEm(agora);
            }
            existente.adicionarEventoLinhaTempo(new EventoLinhaTempo(
                    agora,
                    "MUDANCA_STATUS",
                    anterior != null ? anterior.name() : null,
                    requisicao.status().name(),
                    "Status sincronizado/atualizado para " + requisicao.status().name() + ".",
                    requisicao.idSql() != null ? "SincronizadorDesktop" : "PortalWeb"));
        }

        if (requisicao.prioridade() != null) {
            existente.setPrioridade(requisicao.prioridade());
        }
        if (requisicao.fichaTecnica() != null) {
            existente.setFichaTecnica(requisicao.fichaTecnica());
        }
        existente.setCategoria(resolverCategoria(
                requisicao.categoria() != null ? requisicao.categoria() : existente.getCategoria(),
                existente.getAtivo(),
                existente.getFichaTecnica()));

        existente.setTitulo(requisicao.titulo().trim());
        existente.setProblemaRelatado(requisicao.problemaRelatado().trim());
        existente.setObservacoes(normalizarOpcional(requisicao.observacoes()));
        if (requisicao.valorEstimado() != null) {
            existente.setValorEstimado(requisicao.valorEstimado());
        }

        if (requisicao.laudoTecnico() != null) {
            boolean novoLaudo = existente.getLaudoTecnico() == null;
            LaudoTecnicoEmbutido laudoNormalizado = normalizarLaudo(requisicao.laudoTecnico(), agora);
            if (!novoLaudo && existente.getLaudoTecnico().getEmitidoEm() != null) {
                laudoNormalizado.setEmitidoEm(existente.getLaudoTecnico().getEmitidoEm());
            }
            existente.setLaudoTecnico(laudoNormalizado);
            existente.adicionarEventoLinhaTempo(new EventoLinhaTempo(
                    agora,
                    "LAUDO_EMITIDO",
                    existente.getStatus().name(),
                    existente.getStatus().name(),
                    novoLaudo ? "Laudo tecnico 1:1 emitido." : "Laudo tecnico 1:1 atualizado.",
                    requisicao.idSql() != null ? "SincronizadorDesktop" : "PortalWeb"));
        }

        existente.setVersaoSchema(OrdemServicoDocumento.VERSAO_SCHEMA_ATUAL);
        existente.setAtualizadaEm(agora);

        OrdemServicoDocumento salvo = ordemRepositorio.save(existente);
        return OrdemServicoResposta.deDocumento(salvo);
    }

    /**
     * Atualiza parcialmente a ficha tecnica polimorfica da ordem de servico via
     * {@code PATCH /api/v1/ordens-servico/{id}/ficha-tecnica}.
     *
     * @param id         identificador da ordem no MongoDB
     * @param requisicao nova ficha tecnica polimorfica validada
     * @return ordem de servico atualizada
     * @throws RecursoNaoEncontradoException caso a ordem nao exista
     */
    public OrdemServicoResposta atualizarFichaTecnica(String id, AtualizarFichaTecnicaRequisicao requisicao) {
        OrdemServicoDocumento existente = ordemRepositorio.findById(id)
                .map(migradorSchemaOS::migrarSeNecessario)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ordem de servico nao encontrada com ID: " + id));

        Instant agora = Instant.now();
        existente.setFichaTecnica(requisicao.fichaTecnica());
        if (requisicao.categoria() != null && !requisicao.categoria().isBlank()) {
            existente.setCategoria(requisicao.categoria().trim().toUpperCase(Locale.ROOT));
        } else if (requisicao.fichaTecnica().obterTipoFicha() != null
                && (existente.getCategoria() == null || existente.getCategoria().isBlank())) {
            existente.setCategoria(requisicao.fichaTecnica().obterTipoFicha());
        }
        existente.setVersaoSchema(OrdemServicoDocumento.VERSAO_SCHEMA_ATUAL);
        existente.setAtualizadaEm(agora);

        String autor = (requisicao.autor() != null && !requisicao.autor().isBlank())
                ? requisicao.autor().trim()
                : "PortalWeb";
        existente.adicionarEventoLinhaTempo(new EventoLinhaTempo(
                agora,
                "ATUALIZACAO_FICHA",
                existente.getStatus().name(),
                existente.getStatus().name(),
                "Ficha tecnica (" + requisicao.fichaTecnica().obterTipoFicha() + ") atualizada.",
                autor));

        OrdemServicoDocumento salvo = ordemRepositorio.save(existente);
        return OrdemServicoResposta.deDocumento(salvo);
    }

    /**
     * Executa transicao de status validada pela maquina de estados via
     * {@code PATCH /api/v1/ordens-servico/{id}/status}, registrando evento em {@code linhaDoTempo[]}.
     *
     * @param id         identificador da ordem no MongoDB
     * @param requisicao novo status desejado e observacao opcional
     * @return ordem de servico apos a transicao
     * @throws RecursoNaoEncontradoException caso a ordem nao exista
     * @throws ConflitoNegocioException      caso a transicao de status viole a maquina de estados
     */
    public OrdemServicoResposta atualizarStatus(String id, AtualizarStatusOSRequisicao requisicao) {
        OrdemServicoDocumento existente = ordemRepositorio.findById(id)
                .map(migradorSchemaOS::migrarSeNecessario)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ordem de servico nao encontrada com ID: " + id));

        StatusOrdemServico statusAtual = existente.getStatus() != null
                ? existente.getStatus()
                : StatusOrdemServico.ABERTA;
        StatusOrdemServico novoStatus = requisicao.status();

        if (!statusAtual.podeTransicionarPara(novoStatus)) {
            throw new ConflitoNegocioException(
                    "Transicao de status invalida: nao e permitido alterar de "
                            + statusAtual.name() + " para " + novoStatus.name() + ".");
        }

        Instant agora = Instant.now();
        existente.setStatus(novoStatus);
        existente.setAtualizadaEm(agora);
        if (novoStatus == StatusOrdemServico.CONCLUIDA) {
            existente.setConcluidaEm(agora);
        }

        String descricao = (requisicao.observacao() != null && !requisicao.observacao().isBlank())
                ? requisicao.observacao().trim()
                : "Status alterado de " + statusAtual.name() + " para " + novoStatus.name() + ".";
        String autor = (requisicao.autor() != null && !requisicao.autor().isBlank())
                ? requisicao.autor().trim()
                : "PortalWeb";

        existente.adicionarEventoLinhaTempo(new EventoLinhaTempo(
                agora,
                "MUDANCA_STATUS",
                statusAtual.name(),
                novoStatus.name(),
                descricao,
                autor));

        existente.setVersaoSchema(OrdemServicoDocumento.VERSAO_SCHEMA_ATUAL);
        OrdemServicoDocumento salvo = ordemRepositorio.save(existente);
        return OrdemServicoResposta.deDocumento(salvo);
    }

    /**
     * Remove uma ordem de servico da colecao {@code ordens_servico}.
     *
     * @param id identificador do documento no MongoDB
     * @throws RecursoNaoEncontradoException caso a ordem nao exista
     */
    public void remover(String id) {
        if (!ordemRepositorio.existsById(id)) {
            throw new RecursoNaoEncontradoException("Ordem de servico nao encontrada com ID: " + id);
        }
        ordemRepositorio.deleteById(id);
    }

    /**
     * Gera o proximo protocolo sequencial unico no padrao {@code OS-AAAA-NNNN}.
     *
     * @return protocolo unico gerado
     */
    public String gerarProximoProtocolo() {
        int anoAtual = Year.now().getValue();
        String prefixo = "OS-" + anoAtual + "-";
        List<OrdemServicoDocumento> existentes = ordemRepositorio.findByProtocoloStartingWith(prefixo);
        int maior = 0;
        for (OrdemServicoDocumento doc : existentes) {
            String codigo = doc.getProtocolo();
            if (codigo != null && codigo.startsWith(prefixo)) {
                try {
                    int num = Integer.parseInt(codigo.substring(prefixo.length()));
                    if (num > maior) {
                        maior = num;
                    }
                } catch (NumberFormatException ignored) {
                    // Ignora protocolos fora do sufixo numerico
                }
            }
        }
        return String.format(Locale.ROOT, "%s%04d", prefixo, maior + 1);
    }

    private ClienteResumo resolverClienteResumo(OrdemServicoRequisicao requisicao) {
        if (requisicao.clienteId() != null && !requisicao.clienteId().isBlank()) {
            String idLimpo = requisicao.clienteId().trim();
            ClienteDocumento doc = clienteRepositorio.findById(idLimpo)
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Cliente nao encontrado com ID: " + idLimpo));
            return ClienteResumo.deDocumento(doc);
        }
        if (requisicao.cliente() != null) {
            return requisicao.cliente();
        }
        throw new IllegalArgumentException("Informe o clienteId ou o resumo do cliente da ordem de servico.");
    }

    private AtivoResolvido resolverAtivoResumo(OrdemServicoRequisicao requisicao) {
        if (requisicao.ativoId() != null && !requisicao.ativoId().isBlank()) {
            String idLimpo = requisicao.ativoId().trim();
            AtivoDocumento doc = ativoRepositorio.findById(idLimpo)
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Ativo nao encontrado com ID: " + idLimpo));
            return new AtivoResolvido(AtivoResumo.deDocumento(doc), doc.getFichaTecnica());
        }
        if (requisicao.ativo() != null) {
            return new AtivoResolvido(requisicao.ativo(), null);
        }
        throw new IllegalArgumentException("Informe o ativoId ou o resumo do ativo da ordem de servico.");
    }

    private TecnicoResumo resolverTecnicoResumo(OrdemServicoRequisicao requisicao) {
        if (requisicao.tecnicoId() != null && !requisicao.tecnicoId().isBlank()) {
            String idLimpo = requisicao.tecnicoId().trim();
            TecnicoDocumento doc = tecnicoRepositorio.findById(idLimpo)
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Tecnico nao encontrado com ID: " + idLimpo));
            return TecnicoResumo.deDocumento(doc);
        }
        return requisicao.tecnico();
    }

    private String resolverCategoria(String categoriaInformada, AtivoResumo ativo, FichaTecnicaBase ficha) {
        if (categoriaInformada != null && !categoriaInformada.isBlank()) {
            return categoriaInformada.trim().toUpperCase(Locale.ROOT);
        }
        if (ativo != null && ativo.getCategoria() != null && !ativo.getCategoria().isBlank()) {
            return ativo.getCategoria().trim().toUpperCase(Locale.ROOT);
        }
        if (ficha != null && ficha.obterTipoFicha() != null && !ficha.obterTipoFicha().isBlank()) {
            return ficha.obterTipoFicha().trim().toUpperCase(Locale.ROOT);
        }
        return "SERVICO_GERAL";
    }

    private LaudoTecnicoEmbutido normalizarLaudo(LaudoTecnicoEmbutido laudo, Instant agora) {
        if (laudo == null) {
            return null;
        }
        LaudoTecnicoEmbutido copia = new LaudoTecnicoEmbutido(
                laudo.getDiagnostico().trim(),
                laudo.getCausaRaiz().trim(),
                laudo.getSolucao().trim(),
                laudo.getGarantiaDias() != null ? laudo.getGarantiaDias() : 90,
                normalizarOpcional(laudo.getObservacoes()),
                laudo.getEmitidoEm() != null ? laudo.getEmitidoEm() : agora,
                agora);
        return copia;
    }

    private String normalizarOpcional(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private boolean contemTermo(String campo, String termo) {
        return campo != null && campo.toLowerCase(Locale.ROOT).contains(termo.trim().toLowerCase(Locale.ROOT));
    }

    private record AtivoResolvido(AtivoResumo resumo, FichaTecnicaBase fichaPadrao) {
    }
}
