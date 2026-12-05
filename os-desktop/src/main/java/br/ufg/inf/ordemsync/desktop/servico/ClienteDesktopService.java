package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ClienteRepositorio;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

/**
 * Servico de regras de negocio para manutencao de clientes no aplicativo desktop.
 * Persiste no SQLite local e grava um {@link br.ufg.inf.ordemsync.orm.EventoOutbox}
 * a cada alteracao para sincronizacao assincrona posterior.
 */
public class ClienteDesktopService {

    /** Nome logico da entidade gravada na tabela de outbox. */
    public static final String ENTIDADE_CLIENTE = "CLIENTE";

    private final ClienteRepositorio clienteRepositorio;
    private final OutboxRepositorio outboxRepositorio;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o servico com os repositorios SQLite necessarios.
     *
     * @param clienteRepositorio repositorio de clientes
     * @param outboxRepositorio  repositorio de eventos outbox
     */
    public ClienteDesktopService(ClienteRepositorio clienteRepositorio, OutboxRepositorio outboxRepositorio) {
        this.clienteRepositorio = clienteRepositorio;
        this.outboxRepositorio = outboxRepositorio;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Lista clientes cadastrados, aplicando filtro opcional por trecho do nome.
     *
     * @param filtroNome trecho do nome para pesquisa; quando vazio ou nulo, retorna todos
     * @return lista de clientes ordenada alfabeticamente
     */
    public List<Cliente> listar(String filtroNome) {
        if (filtroNome == null || filtroNome.isBlank()) {
            return clienteRepositorio.listarOrdenadosPorNome();
        }
        return clienteRepositorio.buscarPorNomeContendo(filtroNome.trim());
    }

    /**
     * Cadastra um novo cliente no SQLite e registra evento de criacao no outbox.
     *
     * @param cliente dados do cliente a cadastrar
     * @return cliente persistido com identificador gerado
     * @throws IllegalArgumentException caso nome/documento sejam invalidos ou documento ja exista
     */
    public Cliente cadastrar(Cliente cliente) {
        validarCamposObrigatorios(cliente);
        normalizarCampos(cliente);

        Optional<Cliente> existente = clienteRepositorio.buscarPorDocumento(cliente.getDocumento());
        if (existente.isPresent()) {
            throw new IllegalArgumentException(
                    "Ja existe um cliente cadastrado com o documento " + cliente.getDocumento());
        }

        Cliente salvo = clienteRepositorio.criar(cliente);
        outboxRepositorio.registrar(ENTIDADE_CLIENTE, salvo.getId(), OperacaoOutbox.CRIACAO, serializar(salvo));
        return salvo;
    }

    /**
     * Atualiza os dados de um cliente existente e registra evento de atualizacao no outbox.
     *
     * @param cliente cliente com identificador e campos atualizados
     * @return cliente atualizado
     * @throws IllegalArgumentException caso o ID seja nulo, campos obrigatorios faltem ou o documento conflite
     */
    public Cliente atualizar(Cliente cliente) {
        if (cliente == null || cliente.getId() == null) {
            throw new IllegalArgumentException("Informe um cliente valido com ID para atualizacao.");
        }
        validarCamposObrigatorios(cliente);
        normalizarCampos(cliente);

        Optional<Cliente> porDocumento = clienteRepositorio.buscarPorDocumento(cliente.getDocumento());
        if (porDocumento.isPresent() && !porDocumento.get().getId().equals(cliente.getId())) {
            throw new IllegalArgumentException(
                    "Outro cliente ja possui o documento " + cliente.getDocumento());
        }

        Cliente atualizado = clienteRepositorio.atualizar(cliente);
        outboxRepositorio.registrar(
                ENTIDADE_CLIENTE, atualizado.getId(), OperacaoOutbox.ATUALIZACAO, serializar(atualizado));
        return atualizado;
    }

    /**
     * Remove um cliente pelo identificador e registra evento de exclusao no outbox.
     *
     * @param idCliente identificador do cliente no SQLite
     * @throws IllegalArgumentException caso o cliente nao seja encontrado
     */
    public void remover(Integer idCliente) {
        if (idCliente == null) {
            throw new IllegalArgumentException("Selecione um cliente para exclusao.");
        }
        Cliente existente = clienteRepositorio.buscarPorId(idCliente)
                .orElseThrow(() -> new IllegalArgumentException("Cliente nao encontrado: ID " + idCliente));

        clienteRepositorio.removerPorId(idCliente);
        outboxRepositorio.registrar(ENTIDADE_CLIENTE, idCliente, OperacaoOutbox.EXCLUSAO, serializar(existente));
    }

    /**
     * Retorna a quantidade atual de eventos pendentes na fila local de sincronizacao.
     *
     * @return total de eventos pendentes
     */
    public int contarEventosPendentes() {
        return outboxRepositorio.listarPendentes().size();
    }

    private void validarCamposObrigatorios(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("Os dados do cliente sao obrigatorios.");
        }
        if (cliente.getNome() == null || cliente.getNome().isBlank()) {
            throw new IllegalArgumentException("O nome do cliente e obrigatorio.");
        }
        if (cliente.getDocumento() == null || cliente.getDocumento().isBlank()) {
            throw new IllegalArgumentException("O documento (CPF/CNPJ) do cliente e obrigatorio.");
        }
    }

    private void normalizarCampos(Cliente cliente) {
        cliente.setNome(cliente.getNome().trim());
        cliente.setDocumento(cliente.getDocumento().trim());
        cliente.setTelefone(limparOpcional(cliente.getTelefone()));
        cliente.setEmail(limparOpcional(cliente.getEmail()));
        cliente.setEndereco(limparOpcional(cliente.getEndereco()));
    }

    private String limparOpcional(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private String serializar(Cliente cliente) {
        try {
            return objectMapper.writeValueAsString(cliente);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Nao foi possivel serializar cliente para o outbox", e);
        }
    }
}
