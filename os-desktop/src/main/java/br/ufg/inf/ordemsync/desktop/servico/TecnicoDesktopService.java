package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.Tecnico;
import br.ufg.inf.ordemsync.orm.TecnicoRepositorio;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

/**
 * Servico de regras de negocio para manutencao de tecnicos no aplicativo desktop.
 * Persiste no SQLite local e grava um {@link br.ufg.inf.ordemsync.orm.EventoOutbox}
 * a cada alteracao para sincronizacao posterior.
 */
public class TecnicoDesktopService {

    /** Nome logico da entidade gravada na tabela de outbox. */
    public static final String ENTIDADE_TECNICO = "TECNICO";

    private final TecnicoRepositorio tecnicoRepositorio;
    private final OutboxRepositorio outboxRepositorio;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o servico com os repositorios SQLite necessarios.
     *
     * @param tecnicoRepositorio repositorio de tecnicos
     * @param outboxRepositorio  repositorio de eventos outbox
     */
    public TecnicoDesktopService(TecnicoRepositorio tecnicoRepositorio, OutboxRepositorio outboxRepositorio) {
        this.tecnicoRepositorio = tecnicoRepositorio;
        this.outboxRepositorio = outboxRepositorio;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Lista tecnicos cadastrados, aplicando filtro opcional por trecho do nome.
     *
     * @param filtroNome trecho do nome para pesquisa; quando vazio ou nulo, retorna todos
     * @return lista de tecnicos ordenada por nome
     */
    public List<Tecnico> listar(String filtroNome) {
        if (filtroNome == null || filtroNome.isBlank()) {
            return tecnicoRepositorio.listarOrdenadosPorNome();
        }
        return tecnicoRepositorio.buscarPorNomeContendo(filtroNome.trim());
    }

    /**
     * Lista apenas tecnicos ativos disponiveis para atendimento.
     *
     * @return lista de tecnicos ativos
     */
    public List<Tecnico> listarAtivos() {
        return tecnicoRepositorio.listarAtivos();
    }

    /**
     * Cadastra um novo tecnico no SQLite e registra evento de criacao no outbox.
     *
     * @param tecnico dados do tecnico a cadastrar
     * @return tecnico persistido com identificador gerado
     * @throws IllegalArgumentException caso campos obrigatorios faltem ou o registro profissional ja exista
     */
    public Tecnico cadastrar(Tecnico tecnico) {
        validarCamposObrigatorios(tecnico);
        normalizarCampos(tecnico);

        Optional<Tecnico> existente = tecnicoRepositorio.buscarPorRegistroProfissional(
                tecnico.getRegistroProfissional());
        if (existente.isPresent()) {
            throw new IllegalArgumentException(
                    "Ja existe um tecnico cadastrado com o registro profissional "
                            + tecnico.getRegistroProfissional());
        }

        Tecnico salvo = tecnicoRepositorio.criar(tecnico);
        outboxRepositorio.registrar(ENTIDADE_TECNICO, salvo.getId(), OperacaoOutbox.CRIACAO, serializar(salvo));
        return salvo;
    }

    /**
     * Atualiza os dados de um tecnico existente e registra evento de atualizacao no outbox.
     *
     * @param tecnico tecnico com identificador e campos atualizados
     * @return tecnico atualizado
     * @throws IllegalArgumentException caso o ID seja nulo, campos obrigatorios faltem ou o registro conflite
     */
    public Tecnico atualizar(Tecnico tecnico) {
        if (tecnico == null || tecnico.getId() == null) {
            throw new IllegalArgumentException("Informe um tecnico valido com ID para atualizacao.");
        }
        validarCamposObrigatorios(tecnico);
        normalizarCampos(tecnico);

        Optional<Tecnico> porRegistro = tecnicoRepositorio.buscarPorRegistroProfissional(
                tecnico.getRegistroProfissional());
        if (porRegistro.isPresent() && !porRegistro.get().getId().equals(tecnico.getId())) {
            throw new IllegalArgumentException(
                    "Outro tecnico ja possui o registro profissional " + tecnico.getRegistroProfissional());
        }

        Tecnico atualizado = tecnicoRepositorio.atualizar(tecnico);
        outboxRepositorio.registrar(
                ENTIDADE_TECNICO, atualizado.getId(), OperacaoOutbox.ATUALIZACAO, serializar(atualizado));
        return atualizado;
    }

    /**
     * Remove um tecnico pelo identificador e registra evento de exclusao no outbox.
     *
     * @param idTecnico identificador do tecnico no SQLite
     * @throws IllegalArgumentException caso o tecnico nao seja encontrado
     */
    public void remover(Integer idTecnico) {
        if (idTecnico == null) {
            throw new IllegalArgumentException("Selecione um tecnico para exclusao.");
        }
        Tecnico existente = tecnicoRepositorio.buscarPorId(idTecnico)
                .orElseThrow(() -> new IllegalArgumentException("Tecnico nao encontrado: ID " + idTecnico));

        tecnicoRepositorio.removerPorId(idTecnico);
        outboxRepositorio.registrar(ENTIDADE_TECNICO, idTecnico, OperacaoOutbox.EXCLUSAO, serializar(existente));
    }

    /**
     * Retorna a quantidade atual de eventos pendentes na fila local de sincronizacao.
     *
     * @return total de eventos pendentes
     */
    public int contarEventosPendentes() {
        return outboxRepositorio.listarPendentes().size();
    }

    private void validarCamposObrigatorios(Tecnico tecnico) {
        if (tecnico == null) {
            throw new IllegalArgumentException("Os dados do tecnico sao obrigatorios.");
        }
        if (tecnico.getNome() == null || tecnico.getNome().isBlank()) {
            throw new IllegalArgumentException("O nome do tecnico e obrigatorio.");
        }
        if (tecnico.getEspecialidade() == null || tecnico.getEspecialidade().isBlank()) {
            throw new IllegalArgumentException("A especialidade do tecnico e obrigatoria.");
        }
        if (tecnico.getRegistroProfissional() == null || tecnico.getRegistroProfissional().isBlank()) {
            throw new IllegalArgumentException("O registro profissional do tecnico e obrigatorio.");
        }
    }

    private void normalizarCampos(Tecnico tecnico) {
        tecnico.setNome(tecnico.getNome().trim());
        tecnico.setEspecialidade(tecnico.getEspecialidade().trim());
        tecnico.setRegistroProfissional(tecnico.getRegistroProfissional().trim());
    }

    private String serializar(Tecnico tecnico) {
        try {
            return objectMapper.writeValueAsString(tecnico);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Nao foi possivel serializar tecnico para o outbox", e);
        }
    }
}
