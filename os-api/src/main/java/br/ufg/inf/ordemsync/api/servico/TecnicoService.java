package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.TecnicoRequisicao;
import br.ufg.inf.ordemsync.api.dto.TecnicoResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.RecursoNaoEncontradoException;
import br.ufg.inf.ordemsync.api.modelo.TecnicoDocumento;
import br.ufg.inf.ordemsync.api.repositorio.TecnicoMongoRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Camada de regras de negocio para manutencao de tecnicos persistidos no MongoDB.
 */
@Service
public class TecnicoService {

    private final TecnicoMongoRepository repositorio;

    /**
     * Inicializa o servico com o repositorio MongoDB de tecnicos.
     *
     * @param repositorio repositorio ODM de tecnicos
     */
    public TecnicoService(TecnicoMongoRepository repositorio) {
        this.repositorio = repositorio;
    }

    /**
     * Lista tecnicos cadastrados com filtro opcional por nome e por status ativo.
     *
     * @param filtroNome   trecho opcional do nome para pesquisa
     * @param apenasAtivos quando {@code true}, retorna apenas tecnicos ativos
     * @return lista de tecnicos ordenada por nome
     */
    public List<TecnicoResposta> listar(String filtroNome, Boolean apenasAtivos) {
        List<TecnicoDocumento> documentos;
        if (filtroNome != null && !filtroNome.isBlank()) {
            documentos = repositorio.findByNomeContainingIgnoreCaseOrderByNomeAsc(filtroNome.trim());
            if (Boolean.TRUE.equals(apenasAtivos)) {
                documentos = documentos.stream().filter(TecnicoDocumento::isAtivo).toList();
            }
        } else if (Boolean.TRUE.equals(apenasAtivos)) {
            documentos = repositorio.findByAtivoTrueOrderByNomeAsc();
        } else {
            documentos = repositorio.findAllByOrderByNomeAsc();
        }
        return documentos.stream().map(TecnicoResposta::deDocumento).toList();
    }

    /**
     * Recupera um tecnico pelo identificador no MongoDB.
     *
     * @param id identificador do documento
     * @return tecnico encontrado
     * @throws RecursoNaoEncontradoException caso o ID nao exista
     */
    public TecnicoResposta buscarPorId(String id) {
        TecnicoDocumento documento = repositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tecnico nao encontrado com ID: " + id));
        return TecnicoResposta.deDocumento(documento);
    }

    /**
     * Recupera um tecnico pelo registro profissional unico.
     *
     * @param registroProfissional registro profissional do tecnico
     * @return tecnico encontrado
     * @throws RecursoNaoEncontradoException caso nao exista tecnico com o registro informado
     */
    public TecnicoResposta buscarPorRegistroProfissional(String registroProfissional) {
        TecnicoDocumento documento = repositorio.findByRegistroProfissional(registroProfissional.trim())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Tecnico nao encontrado com registro profissional: " + registroProfissional));
        return TecnicoResposta.deDocumento(documento);
    }

    /**
     * Cadastra um novo tecnico validando unicidade do registro profissional.
     *
     * @param requisicao dados validados do tecnico
     * @return tecnico criado
     * @throws ConflitoNegocioException caso ja exista tecnico com o mesmo registro profissional
     */
    public TecnicoResposta criar(TecnicoRequisicao requisicao) {
        String registroLimpo = requisicao.registroProfissional().trim();
        if (repositorio.existsByRegistroProfissional(registroLimpo)) {
            throw new ConflitoNegocioException(
                    "Ja existe um tecnico cadastrado com o registro profissional: " + registroLimpo);
        }

        Instant agora = Instant.now();
        TecnicoDocumento novo = new TecnicoDocumento();
        novo.setIdSql(requisicao.idSql());
        novo.setNome(requisicao.nome().trim());
        novo.setEspecialidade(requisicao.especialidade().trim());
        novo.setRegistroProfissional(registroLimpo);
        novo.setAtivo(requisicao.ativo() == null || requisicao.ativo());
        novo.setCriadoEm(agora);
        novo.setAtualizadoEm(agora);

        TecnicoDocumento salvo = repositorio.save(novo);
        return TecnicoResposta.deDocumento(salvo);
    }

    /**
     * Atualiza os dados de um tecnico existente no MongoDB.
     *
     * @param id         identificador do tecnico no MongoDB
     * @param requisicao novos dados validados do tecnico
     * @return tecnico atualizado
     * @throws RecursoNaoEncontradoException caso o tecnico nao exista
     * @throws ConflitoNegocioException      caso o registro profissional conflite com outro tecnico
     */
    public TecnicoResposta atualizar(String id, TecnicoRequisicao requisicao) {
        TecnicoDocumento existente = repositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tecnico nao encontrado com ID: " + id));

        String registroLimpo = requisicao.registroProfissional().trim();
        Optional<TecnicoDocumento> porRegistro = repositorio.findByRegistroProfissional(registroLimpo);
        if (porRegistro.isPresent() && !porRegistro.get().getId().equals(id)) {
            throw new ConflitoNegocioException(
                    "Outro tecnico ja possui o registro profissional: " + registroLimpo);
        }

        if (requisicao.idSql() != null) {
            existente.setIdSql(requisicao.idSql());
        }
        existente.setNome(requisicao.nome().trim());
        existente.setEspecialidade(requisicao.especialidade().trim());
        existente.setRegistroProfissional(registroLimpo);
        if (requisicao.ativo() != null) {
            existente.setAtivo(requisicao.ativo());
        }
        existente.setAtualizadoEm(Instant.now());

        TecnicoDocumento salvo = repositorio.save(existente);
        return TecnicoResposta.deDocumento(salvo);
    }

    /**
     * Remove um tecnico existente da colecao no MongoDB.
     *
     * @param id identificador do tecnico no MongoDB
     * @throws RecursoNaoEncontradoException caso o tecnico nao exista
     */
    public void remover(String id) {
        if (!repositorio.existsById(id)) {
            throw new RecursoNaoEncontradoException("Tecnico nao encontrado com ID: " + id);
        }
        repositorio.deleteById(id);
    }
}
