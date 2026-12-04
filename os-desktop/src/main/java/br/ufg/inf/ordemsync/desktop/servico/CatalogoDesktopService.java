package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.CatalogoItem;
import br.ufg.inf.ordemsync.orm.CatalogoItemRepositorio;
import br.ufg.inf.ordemsync.orm.Database;
import br.ufg.inf.ordemsync.orm.OperacaoOutbox;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.TipoCatalogoItem;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Servico de regras de negocio para manutencao do catalogo de pecas e servicos no aplicativo desktop.
 * Persiste {@link CatalogoItem} no SQLite local e registra eventos na tabela {@code eventos_outbox}
 * de forma atomica para sincronizacao via Redis Pub/Sub.
 */
public class CatalogoDesktopService {

    /** Nome logico da entidade gravada na tabela de outbox. */
    public static final String ENTIDADE_CATALOGO = "CATALOGO_ITEM";

    private final Database database;
    private final CatalogoItemRepositorio catalogoRepositorio;
    private final OutboxRepositorio outboxRepositorio;
    private final ObjectMapper objectMapper;

    /**
     * Inicializa o servico com controle transacional SQLite e os repositorios necessarios.
     *
     * @param database            gerenciador transacional SQLite
     * @param catalogoRepositorio repositorio de itens de catalogo
     * @param outboxRepositorio   repositorio de eventos outbox
     */
    public CatalogoDesktopService(
            Database database,
            CatalogoItemRepositorio catalogoRepositorio,
            OutboxRepositorio outboxRepositorio) {
        this.database = database;
        this.catalogoRepositorio = catalogoRepositorio;
        this.outboxRepositorio = outboxRepositorio;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Lista itens de catalogo aplicando filtro opcional por tipo e trecho de codigo ou nome.
     *
     * @param tipo  tipo opcional ({@link TipoCatalogoItem#PECA}, {@link TipoCatalogoItem#SERVICO} ou {@code null})
     * @param termo trecho opcional de codigo ou nome
     * @return lista ordenada de itens
     */
    public List<CatalogoItem> listar(TipoCatalogoItem tipo, String termo) {
        return catalogoRepositorio.buscarPorFiltro(tipo, termo);
    }

    /**
     * Busca um item de catalogo pelo seu identificador no SQLite.
     *
     * @param id identificador do item
     * @return {@link Optional} com o item encontrado
     */
    public Optional<CatalogoItem> buscarPorId(Integer id) {
        return catalogoRepositorio.buscarPorId(id);
    }

    /**
     * Cadastra um novo item no catalogo local e grava atomicamente o evento de criacao no outbox.
     *
     * @param item dados do item de catalogo
     * @return item persistido com ID gerado
     * @throws IllegalArgumentException caso campos obrigatorios faltem ou o codigo ja esteja cadastrado
     */
    public CatalogoItem cadastrar(CatalogoItem item) {
        validarCampos(item);
        normalizarCampos(item);

        if (catalogoRepositorio.buscarPorCodigo(item.getCodigo()).isPresent()) {
            throw new IllegalArgumentException(
                    "Ja existe um item de catalogo cadastrado com o codigo " + item.getCodigo() + ".");
        }

        return database.executarEmTransacao(() -> {
            CatalogoItem salvo = catalogoRepositorio.criar(item);
            outboxRepositorio.registrar(ENTIDADE_CATALOGO, salvo.getId(), OperacaoOutbox.CRIACAO, serializar(salvo));
            return salvo;
        });
    }

    /**
     * Atualiza um item de catalogo existente e grava atomicamente o evento de atualizacao no outbox.
     *
     * @param item item com ID e atributos atualizados
     * @return item atualizado
     * @throws IllegalArgumentException caso o ID seja invalido, campos faltem ou o codigo conflite
     */
    public CatalogoItem atualizar(CatalogoItem item) {
        if (item == null || item.getId() == null) {
            throw new IllegalArgumentException("Selecione um item de catalogo valido para atualizacao.");
        }
        validarCampos(item);
        normalizarCampos(item);

        Optional<CatalogoItem> porCodigo = catalogoRepositorio.buscarPorCodigo(item.getCodigo());
        if (porCodigo.isPresent() && !porCodigo.get().getId().equals(item.getId())) {
            throw new IllegalArgumentException(
                    "Outro item de catalogo ja utiliza o codigo " + item.getCodigo() + ".");
        }

        return database.executarEmTransacao(() -> {
            CatalogoItem atualizado = catalogoRepositorio.atualizar(item);
            outboxRepositorio.registrar(
                    ENTIDADE_CATALOGO, atualizado.getId(), OperacaoOutbox.ATUALIZACAO, serializar(atualizado));
            return atualizado;
        });
    }

    /**
     * Remove um item de catalogo pelo identificador e grava atomicamente o evento de exclusao no outbox.
     *
     * @param idItem identificador do item no SQLite
     * @throws IllegalArgumentException caso o item nao exista
     */
    public void remover(Integer idItem) {
        if (idItem == null) {
            throw new IllegalArgumentException("Selecione um item de catalogo para exclusao.");
        }
        CatalogoItem existente = catalogoRepositorio.buscarPorId(idItem)
                .orElseThrow(() -> new IllegalArgumentException("Item de catalogo nao encontrado: ID " + idItem));

        database.executarEmTransacao(() -> {
            catalogoRepositorio.removerPorId(idItem);
            outboxRepositorio.registrar(ENTIDADE_CATALOGO, idItem, OperacaoOutbox.EXCLUSAO, serializar(existente));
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

    private void validarCampos(CatalogoItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Os dados do item de catalogo sao obrigatorios.");
        }
        if (item.getCodigo() == null || item.getCodigo().isBlank()) {
            throw new IllegalArgumentException("O codigo do item de catalogo e obrigatorio.");
        }
        if (item.getNome() == null || item.getNome().isBlank()) {
            throw new IllegalArgumentException("O nome do item de catalogo e obrigatorio.");
        }
        if (item.getTipo() == null) {
            throw new IllegalArgumentException("Selecione o tipo do item (Peca ou Servico).");
        }
        if (item.getUnidadeMedida() == null || item.getUnidadeMedida().isBlank()) {
            throw new IllegalArgumentException("A unidade de medida e obrigatoria (ex.: UN, HR, KIT).");
        }
        if (item.getValorUnitarioPadrao() == null || item.getValorUnitarioPadrao() < 0.0) {
            throw new IllegalArgumentException("O valor unitario padrao nao pode ser negativo.");
        }
        if (item.getEstoqueAtual() == null || item.getEstoqueAtual() < 0) {
            throw new IllegalArgumentException("O estoque atual nao pode ser negativo.");
        }
    }

    private void normalizarCampos(CatalogoItem item) {
        item.setCodigo(item.getCodigo().trim().toUpperCase(Locale.ROOT));
        item.setNome(item.getNome().trim());
        item.setUnidadeMedida(item.getUnidadeMedida().trim().toUpperCase(Locale.ROOT));
        if (item.getTipo() == TipoCatalogoItem.SERVICO && item.getEstoqueAtual() == null) {
            item.setEstoqueAtual(0);
        }
    }

    private String serializar(CatalogoItem item) {
        try {
            return objectMapper.writeValueAsString(item);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Nao foi possivel serializar item de catalogo para o outbox", e);
        }
    }
}
