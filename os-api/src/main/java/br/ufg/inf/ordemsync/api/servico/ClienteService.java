package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.ClienteRequisicao;
import br.ufg.inf.ordemsync.api.dto.ClienteResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.RecursoNaoEncontradoException;
import br.ufg.inf.ordemsync.api.modelo.ClienteDocumento;
import br.ufg.inf.ordemsync.api.repositorio.ClienteMongoRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Camada de regras de negocio para manutencao de clientes persistidos no MongoDB.
 */
@Service
public class ClienteService {

    private final ClienteMongoRepository repositorio;

    /**
     * Inicializa o servico com o repositorio MongoDB de clientes.
     *
     * @param repositorio repositorio ODM de clientes
     */
    public ClienteService(ClienteMongoRepository repositorio) {
        this.repositorio = repositorio;
    }

    /**
     * Lista todos os clientes ou filtra por trecho do nome quando informado.
     *
     * @param filtroNome trecho opcional para busca por nome
     * @return lista de clientes ordenada alfabeticamente
     */
    public List<ClienteResposta> listar(String filtroNome) {
        List<ClienteDocumento> documentos = (filtroNome == null || filtroNome.isBlank())
                ? repositorio.findAllByOrderByNomeAsc()
                : repositorio.findByNomeContainingIgnoreCaseOrderByNomeAsc(filtroNome.trim());
        return documentos.stream().map(ClienteResposta::deDocumento).toList();
    }

    /**
     * Recupera um cliente pelo identificador no MongoDB.
     *
     * @param id identificador do documento
     * @return cliente encontrado
     * @throws RecursoNaoEncontradoException caso o ID nao exista na colecao
     */
    public ClienteResposta buscarPorId(String id) {
        ClienteDocumento documento = repositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente nao encontrado com ID: " + id));
        return ClienteResposta.deDocumento(documento);
    }

    /**
     * Recupera um cliente pelo numero de documento (CPF/CNPJ).
     *
     * @param numeroDocumento CPF ou CNPJ do cliente
     * @return cliente encontrado
     * @throws RecursoNaoEncontradoException caso nao exista cliente com o documento informado
     */
    public ClienteResposta buscarPorDocumento(String numeroDocumento) {
        ClienteDocumento documento = repositorio.findByDocumento(numeroDocumento.trim())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Cliente nao encontrado com documento: " + numeroDocumento));
        return ClienteResposta.deDocumento(documento);
    }

    /**
     * Cria um novo cliente validando unicidade do CPF/CNPJ.
     *
     * @param requisicao dados validados do cliente
     * @return cliente criado
     * @throws ConflitoNegocioException caso ja exista cliente cadastrado com o mesmo documento
     */
    public ClienteResposta criar(ClienteRequisicao requisicao) {
        String documentoLimpo = requisicao.documento().trim();
        if (repositorio.existsByDocumento(documentoLimpo)) {
            throw new ConflitoNegocioException(
                    "Ja existe um cliente cadastrado com o documento: " + documentoLimpo);
        }

        Instant agora = Instant.now();
        ClienteDocumento novo = new ClienteDocumento();
        novo.setIdSql(requisicao.idSql());
        novo.setNome(requisicao.nome().trim());
        novo.setDocumento(documentoLimpo);
        novo.setTelefone(normalizarOpcional(requisicao.telefone()));
        novo.setEmail(normalizarOpcional(requisicao.email()));
        novo.setEndereco(normalizarOpcional(requisicao.endereco()));
        novo.setCriadoEm(agora);
        novo.setAtualizadoEm(agora);

        ClienteDocumento salvo = repositorio.save(novo);
        return ClienteResposta.deDocumento(salvo);
    }

    /**
     * Atualiza os dados de um cliente existente no MongoDB.
     *
     * @param id         identificador do cliente no MongoDB
     * @param requisicao novos dados validados do cliente
     * @return cliente atualizado
     * @throws RecursoNaoEncontradoException caso o cliente nao exista
     * @throws ConflitoNegocioException      caso o novo documento pertenca a outro cliente
     */
    public ClienteResposta atualizar(String id, ClienteRequisicao requisicao) {
        ClienteDocumento existente = repositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente nao encontrado com ID: " + id));

        String documentoLimpo = requisicao.documento().trim();
        Optional<ClienteDocumento> porDocumento = repositorio.findByDocumento(documentoLimpo);
        if (porDocumento.isPresent() && !porDocumento.get().getId().equals(id)) {
            throw new ConflitoNegocioException(
                    "Outro cliente ja possui o documento: " + documentoLimpo);
        }

        if (requisicao.idSql() != null) {
            existente.setIdSql(requisicao.idSql());
        }
        existente.setNome(requisicao.nome().trim());
        existente.setDocumento(documentoLimpo);
        existente.setTelefone(normalizarOpcional(requisicao.telefone()));
        existente.setEmail(normalizarOpcional(requisicao.email()));
        existente.setEndereco(normalizarOpcional(requisicao.endereco()));
        existente.setAtualizadoEm(Instant.now());

        ClienteDocumento salvo = repositorio.save(existente);
        return ClienteResposta.deDocumento(salvo);
    }

    /**
     * Remove um cliente existente da colecao no MongoDB.
     *
     * @param id identificador do cliente no MongoDB
     * @throws RecursoNaoEncontradoException caso o cliente nao exista
     */
    public void remover(String id) {
        if (!repositorio.existsById(id)) {
            throw new RecursoNaoEncontradoException("Cliente nao encontrado com ID: " + id);
        }
        repositorio.deleteById(id);
    }

    private String normalizarOpcional(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
