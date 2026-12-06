package br.ufg.inf.ordemsync.orm;

/**
 * Categorias padronizadas de ativos atendidos pela assistencia tecnica no OrdemSync.
 */
public enum CategoriaAtivo {

    /** Equipamentos de informatica, telefonia, audio, video e eletronica embarcada. */
    ELETRONICO("Eletronico"),

    /** Automoveis, motocicletas, utilitarios e frotas. */
    VEICULO("Veiculo"),

    /** Sistemas de ar-condicionado, refrigeracao e infraestrutura predial. */
    PREDIAL_CLIMATIZACAO("Predial / Climatizacao"),

    /** Ativos diversos atendidos com atributos tecnicos dinamicos. */
    SERVICO_GERAL("Servico Geral");

    private final String descricao;

    CategoriaAtivo(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna o rotulo legivel em portugues para exibicao em interfaces graficas e relatorios.
     *
     * @return descricao amigavel da categoria
     */
    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
