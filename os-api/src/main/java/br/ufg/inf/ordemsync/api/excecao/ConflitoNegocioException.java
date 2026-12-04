package br.ufg.inf.ordemsync.api.excecao;

/**
 * Excecao lancada quando uma operacao viola uma restricao de unicidade ou estado de negocio.
 */
public class ConflitoNegocioException extends RuntimeException {

    /**
     * Cria a excecao detalhando o conflito detectado.
     *
     * @param mensagem descricao do conflito de negocio
     */
    public ConflitoNegocioException(String mensagem) {
        super(mensagem);
    }
}
