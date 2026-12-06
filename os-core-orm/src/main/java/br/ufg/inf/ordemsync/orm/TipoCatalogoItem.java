package br.ufg.inf.ordemsync.orm;

/**
 * Classificacao dos itens disponiveis no catalogo de orcamento do OrdemSync.
 */
public enum TipoCatalogoItem {

    /** Peca de reposicao, componente ou insumo fisico sujeito a controle de estoque. */
    PECA("Peca"),

    /** Mao de obra, diagnostico ou servico tecnico prestado. */
    SERVICO("Servico");

    private final String descricao;

    TipoCatalogoItem(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna o rotulo legivel em portugues para exibicao em telas e relatorios.
     *
     * @return descricao do tipo de item de catalogo
     */
    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
