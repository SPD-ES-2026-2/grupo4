package br.ufg.inf.ordemsync.orm;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Estados do ciclo de vida de uma {@link OrdemServico} com maquina de estados embutida
 * para validacao rigorosa das transicoes permitidas.
 */
public enum StatusOrdemServico {

    /** Ordem recem-aberta aguardando triagem ou diagnostico tecnico. */
    ABERTA("Aberta"),

    /** Ativo em avaliacao tecnica pelo profissional responsavel. */
    EM_DIAGNOSTICO("Em Diagnostico"),

    /** Orcamento ou parecer enviado aguardando aprovacao do cliente. */
    AGUARDANDO_APROVACAO("Aguardando Aprovacao"),

    /** Servico aprovado em execucao na bancada ou em campo. */
    EM_EXECUCAO("Em Execucao"),

    /** Servico finalizado e encerrado com sucesso (estado terminal). */
    CONCLUIDA("Concluida"),

    /** Ordem cancelada antes da conclusao (estado terminal). */
    CANCELADA("Cancelada");

    private final String descricao;

    StatusOrdemServico(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna o rotulo legivel em portugues para exibicao nas interfaces e relatorios.
     *
     * @return descricao amigavel do status
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Retorna o conjunto imutavel de estados para os quais e permitido transicionar a partir deste status.
     *
     * @return conjunto de proximos estados validos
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
     * Verifica se a transicao direta deste estado para o estado de destino e valida.
     *
     * @param destino proximo status desejado
     * @return {@code true} quando a transicao e permitida pela maquina de estados
     */
    public boolean podeTransicionarPara(StatusOrdemServico destino) {
        if (destino == null) {
            return false;
        }
        return obterProximosStatusPermitidos().contains(destino);
    }

    /**
     * Valida a transicao deste estado para o estado de destino, lancando excecao se for proibida.
     *
     * @param destino proximo status desejado
     * @throws IllegalArgumentException caso o destino seja nulo
     * @throws IllegalStateException    caso a transicao nao seja permitida pela maquina de estados
     */
    public void validarTransicaoPara(StatusOrdemServico destino) {
        if (destino == null) {
            throw new IllegalArgumentException("O status de destino da ordem de servico e obrigatorio.");
        }
        if (!podeTransicionarPara(destino)) {
            throw new IllegalStateException(
                    "Transicao de status invalida: nao e permitido alterar de "
                            + this.name() + " para " + destino.name() + ".");
        }
    }

    /**
     * Indica se este estado e terminal (nao aceita novas transicoes).
     *
     * @return {@code true} para {@link #CONCLUIDA} ou {@link #CANCELADA}
     */
    public boolean isTerminal() {
        return this == CONCLUIDA || this == CANCELADA;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
