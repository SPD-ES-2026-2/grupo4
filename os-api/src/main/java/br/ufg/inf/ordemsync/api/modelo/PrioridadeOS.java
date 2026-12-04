package br.ufg.inf.ordemsync.api.modelo;

/**
 * Niveis de prioridade de atendimento de uma ordem de servico no modelo documental ODM.
 */
public enum PrioridadeOS {

    /** Atendimento programavel sem urgencia. */
    BAIXA,

    /** Atendimento em fila padrao. */
    NORMAL,

    /** Atendimento priorizado. */
    ALTA,

    /** Atendimento critico imediato. */
    URGENTE
}
