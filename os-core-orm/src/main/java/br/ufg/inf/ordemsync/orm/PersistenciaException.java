package br.ufg.inf.ordemsync.orm;

/**
 * Excecao de tempo de execucao lancada quando ocorre falha na camada de persistencia SQLite/ORMLite.
 */
public class PersistenciaException extends RuntimeException {

    /**
     * Cria a excecao com mensagem descritiva e causa original.
     *
     * @param mensagem descricao do erro ocorrido na operacao de banco
     * @param causa    excecao original lancada pelo driver JDBC ou ORMLite
     */
    public PersistenciaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    /**
     * Cria a excecao apenas com mensagem descritiva.
     *
     * @param mensagem descricao do erro ocorrido
     */
    public PersistenciaException(String mensagem) {
        super(mensagem);
    }
}
