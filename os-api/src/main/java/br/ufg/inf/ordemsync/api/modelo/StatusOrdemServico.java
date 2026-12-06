package br.ufg.inf.ordemsync.api.modelo;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Estados do ciclo de vida de uma ordem de servico na API ODM, espelhando a maquina
 * de estados definida no modulo relacional.
 */
public enum StatusOrdemServico {

    /** Ordem recem-aberta aguardando triagem ou diagnostico. */
    ABERTA,

    /** Ativo em avaliacao tecnica. */
    EM_DIAGNOSTICO,

    /** Aguardando aprovacao do cliente. */
    AGUARDANDO_APROVACAO,

    /** Servico aprovado em execucao. */
    EM_EXECUCAO,

    /** Servico concluido (estado terminal). */
    CONCLUIDA,

    /** Ordem cancelada (estado terminal). */
    CANCELADA;

    /**
     * Retorna o conjunto de proximos estados validos a partir deste status.
     *
     * @return conjunto imutavel de estados de destino permitidos
     */
    public Set<StatusOrdemServico> obterProximosStatusPermitidos() {
        return switch (this) {
            case ABERTA -> Collections.unmodifiableSet(EnumSet.of(EM_DIAGNOSTICO, CANCELADA));
            case EM_DIAGNOSTICO -> Collections.unmodifiableSet(
                    EnumSet.of(AGUARDANDO_APROVACAO, EM_EXECUCAO, CANCELADA));
            case AGUARDANDO_APROVACAO -> Collections.unmodifiableSet(
                    EnumSet.of(EM_EXECUCAO, EM_DIAGNOSTICO, CANCELADA));
            case EM_EXECUCAO -> Collections.unmodifiableSet(
                    EnumSet.of(CONCLUIDA, AGUARDANDO_APROVACAO, CANCELADA));
            case CONCLUIDA, CANCELADA -> Collections.emptySet();
        };
    }

    /**
     * Verifica se e permitido transicionar diretamente para o estado informado.
     *
     * @param destino proximo status pretendido
     * @return {@code true} se a transicao for valida
     */
    public boolean podeTransicionarPara(StatusOrdemServico destino) {
        return destino != null && obterProximosStatusPermitidos().contains(destino);
    }
}
