package br.ufg.inf.ordemsync.orm;

/**
 * Niveis de prioridade de atendimento de uma {@link OrdemServico}.
 */
public enum PrioridadeOS {

    /** Atendimento programavel sem urgencia operacional. */
    BAIXA("Baixa"),

    /** Atendimento em fila padrao de SLA. */
    NORMAL("Normal"),

    /** Atendimento priorizado com impacto relevante ao cliente. */
    ALTA("Alta"),

    /** Atendimento critico com acao imediata. */
    URGENTE("Urgente");

    private final String descricao;

    PrioridadeOS(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna o rotulo legivel em portugues da prioridade.
     *
     * @return descricao amigavel da prioridade
     */
    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
