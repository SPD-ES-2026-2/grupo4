package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.CatalogoItemRequisicao;
import br.ufg.inf.ordemsync.api.dto.CatalogoItemResposta;
import br.ufg.inf.ordemsync.api.excecao.ConflitoNegocioException;
import br.ufg.inf.ordemsync.api.excecao.RecursoNaoEncontradoException;
import br.ufg.inf.ordemsync.api.modelo.CatalogoItemDocumento;
import br.ufg.inf.ordemsync.api.modelo.TipoCatalogoItem;
import br.ufg.inf.ordemsync.api.repositorio.CatalogoItemMongoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Servico de regras de negocio para manutencao da colecao {@code catalogo_itens} no MongoDB.
 */
@Service
public class CatalogoItemService {

    private final CatalogoItemMongoRepository catalogoRepositorio;

    /**
     * Inicializa o servico com o repositorio MongoDB do catalogo.
     *
     * @param catalogoRepositorio repositorio da colecao {@code catalogo_itens}
     */
    public CatalogoItemService(CatalogoItemMongoRepository catalogoRepositorio) {
        this.catalogoRepositorio = catalogoRepositorio;
    }

    /**
     * Lista itens do catalogo aplicando filtro opcional por tipo e trecho de codigo ou nome.
     *
     * @param tipo  tipo opcional ({@link TipoCatalogoItem#PECA} ou {@link TipoCatalogoItem#SERVICO})
     * @param termo trecho opcional de codigo ou nome
     * @return lista ordenada de itens do catalogo
     */
    public List<CatalogoItemResposta> listar(TipoCatalogoItem tipo, String termo) {
        List<CatalogoItemDocumento> documentos = tipo != null
                ? catalogoRepositorio.findByTipoOrderByNomeAsc(tipo)
                : catalogoRepositorio.findAllByOrderByNomeAsc();

        return documentos.stream()
                .filter(doc -> termo == null || termo.isBlank()
                        || contemTermo(doc.getCodigo(), termo)
                        || contemTermo(doc.getNome(), termo))
                .map(CatalogoItemResposta::deDocumento)
                .toList();
    }

    /**
     * Consulta um item de catalogo pelo ObjectId no MongoDB.
     *
     * @param id identificador do documento
     * @return item encontrado
     * @throws RecursoNaoEncontradoException caso o item nao exista
     */
    public CatalogoItemResposta buscarPorId(String id) {
        CatalogoItemDocumento documento = catalogoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Item de catalogo nao encontrado com ID: " + id));
        return CatalogoItemResposta.deDocumento(documento);
    }

    /**
     * Consulta um item de catalogo pelo seu codigo unico normalizado.
     *
     * @param codigo codigo unico do item
     * @return item encontrado
     * @throws RecursoNaoEncontradoException caso nenhum item possua o codigo informado
     */
    public CatalogoItemResposta buscarPorCodigo(String codigo) {
        String codigoNormalizado = codigo.trim().toUpperCase(Locale.ROOT);
        CatalogoItemDocumento documento = catalogoRepositorio.findByCodigo(codigoNormalizado)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Item de catalogo nao encontrado com codigo: " + codigoNormalizado));
        return CatalogoItemResposta.deDocumento(documento);
    }

    /**
     * Cadastra um novo item na colecao {@code catalogo_itens} garantindo unicidade do codigo.
     *
     * @param requisicao dados validados do item
     * @return item criado
     * @throws ConflitoNegocioException caso o codigo ja esteja cadastrado
     */
    public CatalogoItemResposta criar(CatalogoItemRequisicao requisicao) {
        String codigoNormalizado = requisicao.codigo().trim().toUpperCase(Locale.ROOT);
        if (catalogoRepositorio.existsByCodigo(codigoNormalizado)) {
            throw new ConflitoNegocioException(
                    "Ja existe um item de catalogo cadastrado com o codigo: " + codigoNormalizado);
        }

        CatalogoItemDocumento documento = new CatalogoItemDocumento(
                codigoNormalizado,
                requisicao.nome().trim(),
                requisicao.tipo(),
                requisicao.unidadeMedida().trim().toUpperCase(Locale.ROOT),
                requisicao.valorUnitarioPadrao().setScale(2, RoundingMode.HALF_UP),
                requisicao.estoqueAtual() != null ? requisicao.estoqueAtual() : 0);
        documento.setIdSql(requisicao.idSql());

        return CatalogoItemResposta.deDocumento(catalogoRepositorio.save(documento));
    }

    /**
     * Atualiza integralmente os dados de um item existente no catalogo.
     *
     * @param id         identificador do documento no MongoDB
     * @param requisicao dados atualizados
     * @return item atualizado
     * @throws RecursoNaoEncontradoException caso o item nao exista
     * @throws ConflitoNegocioException      caso o novo codigo conflite com outro registro
     */
    public CatalogoItemResposta atualizar(String id, CatalogoItemRequisicao requisicao) {
        CatalogoItemDocumento existente = catalogoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Item de catalogo nao encontrado com ID: " + id));

        String novoCodigo = requisicao.codigo().trim().toUpperCase(Locale.ROOT);
        Optional<CatalogoItemDocumento> porCodigo = catalogoRepositorio.findByCodigo(novoCodigo);
        if (porCodigo.isPresent() && !porCodigo.get().getId().equals(id)) {
            throw new ConflitoNegocioException(
                    "Outro item de catalogo ja utiliza o codigo: " + novoCodigo);
        }

        if (requisicao.idSql() != null) {
            existente.setIdSql(requisicao.idSql());
        }
        existente.setCodigo(novoCodigo);
        existente.setNome(requisicao.nome().trim());
        existente.setTipo(requisicao.tipo());
        existente.setUnidadeMedida(requisicao.unidadeMedida().trim().toUpperCase(Locale.ROOT));
        BigDecimal valor = requisicao.valorUnitarioPadrao() != null
                ? requisicao.valorUnitarioPadrao().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        existente.setValorUnitarioPadrao(valor);
        existente.setEstoqueAtual(requisicao.estoqueAtual() != null ? requisicao.estoqueAtual() : 0);
        existente.setAtualizadoEm(Instant.now());

        return CatalogoItemResposta.deDocumento(catalogoRepositorio.save(existente));
    }

    /**
     * Remove um item de catalogo da colecao {@code catalogo_itens}.
     *
     * @param id identificador do documento no MongoDB
     * @throws RecursoNaoEncontradoException caso o item nao exista
     */
    public void remover(String id) {
        if (!catalogoRepositorio.existsById(id)) {
            throw new RecursoNaoEncontradoException("Item de catalogo nao encontrado com ID: " + id);
        }
        catalogoRepositorio.deleteById(id);
    }

    private boolean contemTermo(String campo, String termo) {
        return campo != null && campo.toLowerCase(Locale.ROOT).contains(termo.trim().toLowerCase(Locale.ROOT));
    }
}
