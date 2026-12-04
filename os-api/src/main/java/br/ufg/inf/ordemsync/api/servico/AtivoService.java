package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.AtivoRequisicao;
import br.ufg.inf.ordemsync.api.dto.AtivoResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.RecursoNaoEncontradoException;
import br.ufg.inf.ordemsync.api.modelo.AtivoDocumento;
import br.ufg.inf.ordemsync.api.repositorio.AtivoMongoRepository;
import br.ufg.inf.ordemsync.api.repositorio.ClienteMongoRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Camada de regras de negocio para manutencao de ativos e fichas tecnicas polimorficas no MongoDB.
 */
@Service
public class AtivoService {

    private final AtivoMongoRepository ativoRepositorio;
    private final ClienteMongoRepository clienteRepositorio;

    /**
     * Inicializa o servico com os repositorios MongoDB de ativos e clientes.
     *
     * @param ativoRepositorio   repositorio ODM da colecao {@code ativos}
     * @param clienteRepositorio repositorio ODM da colecao {@code clientes}
     */
    public AtivoService(AtivoMongoRepository ativoRepositorio, ClienteMongoRepository clienteRepositorio) {
        this.ativoRepositorio = ativoRepositorio;
        this.clienteRepositorio = clienteRepositorio;
    }

    /**
     * Lista ativos cadastrados com filtros opcionais por cliente, categoria e termo textual.
     *
     * @param clienteId identificador opcional do cliente proprietario no MongoDB
     * @param categoria codigo opcional da categoria
     * @param termo     trecho opcional para busca por identificador unico, marca ou modelo
     * @return lista de ativos correspondente
     */
    public List<AtivoResposta> listar(String clienteId, String categoria, String termo) {
        List<AtivoDocumento> documentos;
        if (clienteId != null && !clienteId.isBlank()) {
            documentos = ativoRepositorio.findByClienteIdOrderByModeloAsc(clienteId.trim());
        } else if (categoria != null && !categoria.isBlank()) {
            documentos = ativoRepositorio.findByCategoriaOrderByModeloAsc(
                    categoria.trim().toUpperCase(Locale.ROOT));
        } else {
            documentos = ativoRepositorio.findAllByOrderByMarcaAscModeloAsc();
        }

        if (termo != null && !termo.isBlank()) {
            String filtro = termo.trim().toLowerCase(Locale.ROOT);
            documentos = documentos.stream()
                    .filter(doc -> contemTermo(doc.getIdentificadorUnico(), filtro)
                            || contemTermo(doc.getMarca(), filtro)
                            || contemTermo(doc.getModelo(), filtro)
                            || contemTermo(doc.getDescricaoResumida(), filtro))
                    .toList();
        }

        if (clienteId != null && !clienteId.isBlank() && categoria != null && !categoria.isBlank()) {
            String catNormalizada = categoria.trim().toUpperCase(Locale.ROOT);
            documentos = documentos.stream()
                    .filter(doc -> catNormalizada.equalsIgnoreCase(doc.getCategoria()))
                    .toList();
        }

        return documentos.stream().map(AtivoResposta::deDocumento).toList();
    }

    /**
     * Recupera um ativo pelo identificador do documento no MongoDB.
     *
     * @param id identificador do documento
     * @return ativo encontrado
     * @throws RecursoNaoEncontradoException caso o ativo nao exista
     */
    public AtivoResposta buscarPorId(String id) {
        AtivoDocumento documento = ativoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ativo nao encontrado com ID: " + id));
        return AtivoResposta.deDocumento(documento);
    }

    /**
     * Recupera um ativo pelo identificador unico (serial, placa ou patrimonio).
     *
     * @param identificadorUnico identificador unico do ativo
     * @return ativo encontrado
     * @throws RecursoNaoEncontradoException caso o identificador nao exista
     */
    public AtivoResposta buscarPorIdentificadorUnico(String identificadorUnico) {
        AtivoDocumento documento = ativoRepositorio.findByIdentificadorUnico(identificadorUnico.trim())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ativo nao encontrado com identificador unico: " + identificadorUnico));
        return AtivoResposta.deDocumento(documento);
    }

    /**
     * Cadastra um novo ativo validando a existencia do cliente proprietario e unicidade do identificador.
     *
     * @param requisicao dados validados do ativo e sua ficha tecnica polimorfica
     * @return ativo criado
     * @throws RecursoNaoEncontradoException caso o cliente proprietario nao exista no MongoDB
     * @throws ConflitoNegocioException      caso o identificador unico ja esteja em uso
     */
    public AtivoResposta criar(AtivoRequisicao requisicao) {
        String clienteIdLimpo = requisicao.clienteId().trim();
        if (!clienteRepositorio.existsById(clienteIdLimpo)) {
            throw new RecursoNaoEncontradoException(
                    "Cliente proprietario nao encontrado com ID: " + clienteIdLimpo);
        }

        String identificadorLimpo = requisicao.identificadorUnico().trim();
        if (ativoRepositorio.existsByIdentificadorUnico(identificadorLimpo)) {
            throw new ConflitoNegocioException(
                    "Ja existe um ativo cadastrado com o identificador unico: " + identificadorLimpo);
        }

        Instant agora = Instant.now();
        AtivoDocumento novo = new AtivoDocumento();
        novo.setIdSql(requisicao.idSql());
        novo.setClienteId(clienteIdLimpo);
        novo.setClienteIdSql(requisicao.clienteIdSql());
        novo.setCategoria(requisicao.categoria().trim().toUpperCase(Locale.ROOT));
        novo.setIdentificadorUnico(identificadorLimpo);
        novo.setMarca(requisicao.marca().trim());
        novo.setModelo(requisicao.modelo().trim());
        novo.setDescricaoResumida(normalizarOpcional(requisicao.descricaoResumida()));
        novo.setFichaTecnica(requisicao.fichaTecnica());
        novo.setCriadoEm(agora);
        novo.setAtualizadoEm(agora);

        AtivoDocumento salvo = ativoRepositorio.save(novo);
        return AtivoResposta.deDocumento(salvo);
    }

    /**
     * Atualiza os dados de um ativo existente no MongoDB.
     *
     * @param id         identificador do ativo no MongoDB
     * @param requisicao novos dados validados do ativo
     * @return ativo atualizado
     * @throws RecursoNaoEncontradoException caso o ativo ou o cliente proprietario nao exista
     * @throws ConflitoNegocioException      caso o identificador unico conflite com outro ativo
     */
    public AtivoResposta atualizar(String id, AtivoRequisicao requisicao) {
        AtivoDocumento existente = ativoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ativo nao encontrado com ID: " + id));

        String clienteIdLimpo = requisicao.clienteId().trim();
        if (!clienteRepositorio.existsById(clienteIdLimpo)) {
            throw new RecursoNaoEncontradoException(
                    "Cliente proprietario nao encontrado com ID: " + clienteIdLimpo);
        }

        String identificadorLimpo = requisicao.identificadorUnico().trim();
        Optional<AtivoDocumento> porIdentificador = ativoRepositorio.findByIdentificadorUnico(identificadorLimpo);
        if (porIdentificador.isPresent() && !porIdentificador.get().getId().equals(id)) {
            throw new ConflitoNegocioException(
                    "Outro ativo ja possui o identificador unico: " + identificadorLimpo);
        }

        if (requisicao.idSql() != null) {
            existente.setIdSql(requisicao.idSql());
        }
        if (requisicao.clienteIdSql() != null) {
            existente.setClienteIdSql(requisicao.clienteIdSql());
        }
        existente.setClienteId(clienteIdLimpo);
        existente.setCategoria(requisicao.categoria().trim().toUpperCase(Locale.ROOT));
        existente.setIdentificadorUnico(identificadorLimpo);
        existente.setMarca(requisicao.marca().trim());
        existente.setModelo(requisicao.modelo().trim());
        existente.setDescricaoResumida(normalizarOpcional(requisicao.descricaoResumida()));
        if (requisicao.fichaTecnica() != null) {
            existente.setFichaTecnica(requisicao.fichaTecnica());
        }
        existente.setAtualizadoEm(Instant.now());

        AtivoDocumento salvo = ativoRepositorio.save(existente);
        return AtivoResposta.deDocumento(salvo);
    }

    /**
     * Remove um ativo existente da colecao no MongoDB.
     *
     * @param id identificador do ativo no MongoDB
     * @throws RecursoNaoEncontradoException caso o ativo nao exista
     */
    public void remover(String id) {
        if (!ativoRepositorio.existsById(id)) {
            throw new RecursoNaoEncontradoException("Ativo nao encontrado com ID: " + id);
        }
        ativoRepositorio.deleteById(id);
    }

    private String normalizarOpcional(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private boolean contemTermo(String campo, String termoMinusculo) {
        return campo != null && campo.toLowerCase(Locale.ROOT).contains(termoMinusculo);
    }
}
