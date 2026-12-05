package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.TemplateCategoriaRequisicao;
import br.ufg.inf.ordemsync.api.dto.TemplateCategoriaResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.RecursoNaoEncontradoException;
import br.ufg.inf.ordemsync.api.modelo.CampoTemplate;
import br.ufg.inf.ordemsync.api.modelo.TemplateCategoriaDocumento;
import br.ufg.inf.ordemsync.api.repositorio.TemplateCategoriaMongoRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Camada de regras de negocio para consulta e criacao de templates de categoria no MongoDB.
 */
@Service
public class TemplateCategoriaService {

    private final TemplateCategoriaMongoRepository repositorio;

    /**
     * Inicializa o servico com o repositorio ODM de templates de categoria.
     *
     * @param repositorio repositorio MongoDB da colecao {@code templates_categoria}
     */
    public TemplateCategoriaService(TemplateCategoriaMongoRepository repositorio) {
        this.repositorio = repositorio;
    }

    /**
     * Lista todos os templates de categoria ordenados pelo nome de exibicao.
     *
     * @return lista completa de templates
     */
    public List<TemplateCategoriaResposta> listarTodos() {
        return repositorio.findAllByOrderByNomeExibicaoAsc()
                .stream()
                .map(TemplateCategoriaResposta::deDocumento)
                .toList();
    }

    /**
     * Recupera um template pelo identificador do documento no MongoDB.
     *
     * @param id identificador do documento
     * @return template encontrado
     * @throws RecursoNaoEncontradoException caso o ID nao exista
     */
    public TemplateCategoriaResposta buscarPorId(String id) {
        TemplateCategoriaDocumento documento = repositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Template de categoria nao encontrado com ID: " + id));
        return TemplateCategoriaResposta.deDocumento(documento);
    }

    /**
     * Recupera um template pelo codigo unico da categoria.
     *
     * @param codigoCategoria codigo da categoria (ex.: {@code ELETRONICO})
     * @return template encontrado
     * @throws RecursoNaoEncontradoException caso o codigo nao exista
     */
    public TemplateCategoriaResposta buscarPorCodigo(String codigoCategoria) {
        String codigoNormalizado = normalizarCodigo(codigoCategoria);
        TemplateCategoriaDocumento documento = repositorio.findByCodigoCategoria(codigoNormalizado)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Template de categoria nao encontrado para o codigo: " + codigoNormalizado));
        return TemplateCategoriaResposta.deDocumento(documento);
    }

    /**
     * Cadastra um novo template de categoria customizado, garantindo unicidade do codigo.
     *
     * @param requisicao dados validados do novo template
     * @return template persistido
     * @throws ConflitoNegocioException caso ja exista template com o mesmo codigo
     */
    public TemplateCategoriaResposta criar(TemplateCategoriaRequisicao requisicao) {
        String codigoNormalizado = normalizarCodigo(requisicao.codigoCategoria());
        if (repositorio.existsByCodigoCategoria(codigoNormalizado)) {
            throw new ConflitoNegocioException(
                    "Ja existe um template cadastrado para a categoria: " + codigoNormalizado);
        }

        List<String> checklistLimpo = requisicao.checklistInspecao() == null
                ? List.of()
                : requisicao.checklistInspecao().stream()
                        .map(String::trim)
                        .filter(item -> !item.isEmpty())
                        .toList();

        List<CampoTemplate> camposLimpos = requisicao.camposTecnicos() == null
                ? List.of()
                : requisicao.camposTecnicos().stream()
                        .map(campo -> new CampoTemplate(
                                campo.getChave().trim(),
                                campo.getRotulo().trim(),
                                campo.getUnidade() == null ? "" : campo.getUnidade().trim(),
                                campo.isObrigatorio()))
                        .toList();

        Instant agora = Instant.now();
        TemplateCategoriaDocumento novo = new TemplateCategoriaDocumento();
        novo.setCodigoCategoria(codigoNormalizado);
        novo.setNomeExibicao(requisicao.nomeExibicao().trim());
        novo.setDescricao(requisicao.descricao() == null ? "" : requisicao.descricao().trim());
        novo.setPadraoSistema(false);
        novo.setChecklistInspecao(checklistLimpo);
        novo.setCamposTecnicos(camposLimpos);
        novo.setCriadoEm(agora);
        novo.setAtualizadoEm(agora);

        TemplateCategoriaDocumento salvo = repositorio.save(novo);
        return TemplateCategoriaResposta.deDocumento(salvo);
    }

    private String normalizarCodigo(String codigo) {
        return codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
    }
}
