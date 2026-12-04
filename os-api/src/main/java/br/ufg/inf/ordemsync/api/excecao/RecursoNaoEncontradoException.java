package br.ufg.inf.ordemsync.api.excecao;

/**
 * Excecao lancada quando um recurso solicitado nao e localizado no banco de dados.
 */
public class RecursoNaoEncontradoException extends RuntimeException {

    /**
     * Cria a excecao com mensagem explicativa sobre o recurso ausente.
     *
     * @param mensagem descricao do recurso nao encontrado
     */
    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
