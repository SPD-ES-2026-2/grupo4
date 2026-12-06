package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.AtivoRepositorio;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

/**
 * Servico de regras de negocio para manutencao de ativos no aplicativo desktop.
 * Persiste no SQLite local respeitando o vinculo 1:N com {@link Cliente} e registra
 * um {@link br.ufg.inf.ordemsync.orm.EventoOutbox} a cada alteracao.
 */
public class AtivoDesktopService {

    /** Nome logico da entidade gravada na tabela de outbox. */
    public static final String ENTIDADE_ATIVO = "ATIVO";

    private final AtivoRepositorio ativoRepositorio;
    private final ClienteRepositorio clienteRepositorio;
    private final OutboxRepositorio outboxRepositorio;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o servico com os repositorios SQLite necessarios.
     *
     * @param ativoRepositorio   repositorio de ativos
     * @param clienteRepositorio repositorio de clientes para validacao do vinculo 1:N
     * @param outboxRepositorio  repositorio de eventos outbox
     */
    public AtivoDesktopService(
            AtivoRepositorio ativoRepositorio,
            ClienteRepositorio clienteRepositorio,
            OutboxRepositorio outboxRepositorio) {
        this.ativoRepositorio = ativoRepositorio;
        this.clienteRepositorio = clienteRepositorio;
        this.outboxRepositorio = outboxRepositorio;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Lista ativos cadastrados, aplicando filtro textual opcional por identificador, marca ou modelo.
     *
     * @param filtroTermo trecho de busca opcional
     * @return lista de ativos ordenada
     */
    public List<Ativo> listar(String filtroTermo) {
        if (filtroTermo == null || filtroTermo.isBlank()) {
            return ativoRepositorio.listarOrdenadosPorModelo();
        }
        return ativoRepositorio.buscarPorTermo(filtroTermo.trim());
    }

    /**
     * Lista todos os ativos vinculados a um cliente especifico.
     *
     * @param idCliente identificador numerico do cliente
     * @return lista de ativos do cliente
     */
    public List<Ativo> listarPorCliente(Integer idCliente) {
        return ativoRepositorio.buscarPorClienteId(idCliente);
    }

    /**
     * Lista os clientes disponiveis no SQLite para selecao no cadastro de ativos.
     *
     * @return lista de clientes ordenada por nome
     */
    public List<Cliente> listarClientesDisponiveis() {
        return clienteRepositorio.listarOrdenadosPorNome();
    }

    /**
     * Cadastra um novo ativo no SQLite e registra evento de criacao no outbox.
     *
     * @param ativo dados do ativo a cadastrar
     * @return ativo persistido com identificador gerado
     * @throws IllegalArgumentException caso campos obrigatorios faltem, o cliente nao exista
     *                                  ou o identificador unico ja esteja cadastrado
     */
    public Ativo cadastrar(Ativo ativo) {
        validarCamposObrigatorios(ativo);
        normalizarCampos(ativo);
        Cliente clientePersistido = validarClienteExistente(ativo.getCliente());
        ativo.setCliente(clientePersistido);

        Optional<Ativo> existente = ativoRepositorio.buscarPorIdentificadorUnico(ativo.getIdentificadorUnico());
        if (existente.isPresent()) {
            throw new IllegalArgumentException(
                    "Ja existe um ativo cadastrado com o identificador " + ativo.getIdentificadorUnico());
        }

        Ativo salvo = ativoRepositorio.criar(ativo);
        outboxRepositorio.registrar(ENTIDADE_ATIVO, salvo.getId(), OperacaoOutbox.CRIACAO, serializar(salvo));
        return salvo;
    }

    /**
     * Atualiza os dados de um ativo existente e registra evento de atualizacao no outbox.
     *
     * @param ativo ativo com identificador e campos atualizados
     * @return ativo atualizado
     * @throws IllegalArgumentException caso o ID seja nulo, campos obrigatorios faltem,
     *                                  o cliente nao exista ou o identificador unico conflite
     */
    public Ativo atualizar(Ativo ativo) {
        if (ativo == null || ativo.getId() == null) {
            throw new IllegalArgumentException("Informe um ativo valido com ID para atualizacao.");
        }
        validarCamposObrigatorios(ativo);
        normalizarCampos(ativo);
        Cliente clientePersistido = validarClienteExistente(ativo.getCliente());
        ativo.setCliente(clientePersistido);

        Optional<Ativo> porIdentificador = ativoRepositorio.buscarPorIdentificadorUnico(ativo.getIdentificadorUnico());
        if (porIdentificador.isPresent() && !porIdentificador.get().getId().equals(ativo.getId())) {
            throw new IllegalArgumentException(
                    "Outro ativo ja possui o identificador " + ativo.getIdentificadorUnico());
        }

        Ativo atualizado = ativoRepositorio.atualizar(ativo);
        outboxRepositorio.registrar(
                ENTIDADE_ATIVO, atualizado.getId(), OperacaoOutbox.ATUALIZACAO, serializar(atualizado));
        return atualizado;
    }

    /**
     * Remove um ativo pelo identificador e registra evento de exclusao no outbox.
     *
     * @param idAtivo identificador do ativo no SQLite
     * @throws IllegalArgumentException caso o ativo nao seja encontrado
     */
    public void remover(Integer idAtivo) {
        if (idAtivo == null) {
            throw new IllegalArgumentException("Selecione um ativo para exclusao.");
        }
        Ativo existente = ativoRepositorio.buscarPorId(idAtivo)
                .orElseThrow(() -> new IllegalArgumentException("Ativo nao encontrado: ID " + idAtivo));

        ativoRepositorio.removerPorId(idAtivo);
        outboxRepositorio.registrar(ENTIDADE_ATIVO, idAtivo, OperacaoOutbox.EXCLUSAO, serializar(existente));
    }

    /**
     * Retorna a quantidade atual de eventos pendentes na fila local de sincronizacao.
     *
     * @return total de eventos pendentes
     */
    public int contarEventosPendentes() {
        return outboxRepositorio.listarPendentes().size();
    }

    private void validarCamposObrigatorios(Ativo ativo) {
        if (ativo == null) {
            throw new IllegalArgumentException("Os dados do ativo sao obrigatorios.");
        }
        if (ativo.getCliente() == null || ativo.getCliente().getId() == null) {
            throw new IllegalArgumentException("Selecione o cliente proprietario do ativo.");
        }
        if (ativo.getCategoria() == null) {
            throw new IllegalArgumentException("A categoria do ativo e obrigatoria.");
        }
        if (ativo.getIdentificadorUnico() == null || ativo.getIdentificadorUnico().isBlank()) {
            throw new IllegalArgumentException("O identificador unico (serial, placa ou patrimonio) e obrigatorio.");
        }
        if (ativo.getMarca() == null || ativo.getMarca().isBlank()) {
            throw new IllegalArgumentException("A marca do ativo e obrigatoria.");
        }
        if (ativo.getModelo() == null || ativo.getModelo().isBlank()) {
            throw new IllegalArgumentException("O modelo do ativo e obrigatorio.");
        }
    }

    private Cliente validarClienteExistente(Cliente cliente) {
        return clienteRepositorio.buscarPorId(cliente.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cliente nao encontrado no SQLite: ID " + cliente.getId()));
    }

    private void normalizarCampos(Ativo ativo) {
        ativo.setIdentificadorUnico(ativo.getIdentificadorUnico().trim());
        ativo.setMarca(ativo.getMarca().trim());
        ativo.setModelo(ativo.getModelo().trim());
        String descricao = ativo.getDescricaoResumida();
        ativo.setDescricaoResumida(descricao == null ? "" : descricao.trim());
    }

    private String serializar(Ativo ativo) {
        try {
            return objectMapper.writeValueAsString(ativo);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Nao foi possivel serializar ativo para o outbox", e);
        }
    }
}
