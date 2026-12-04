package br.ufg.inf.ordemsync.api.excecao;

import jakarta.validation.ConstraintViolationException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manipulador global de excecoes REST que padroniza respostas de erro segundo a RFC 9457 ({@link ProblemDetail}).
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TratadorExcecoesGlobal {

    /**
     * Construtor padrao utilizado pelo container Spring.
     */
    public TratadorExcecoesGlobal() {
    }

    /**
     * Converte {@link RecursoNaoEncontradoException} em resposta HTTP 404 com {@link ProblemDetail}.
     *
     * @param ex excecao de recurso nao encontrado
     * @return detalhamento do erro no formato RFC 9457
     */
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ProblemDetail tratarNaoEncontrado(RecursoNaoEncontradoException ex) {
        ProblemDetail detalhe = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        detalhe.setTitle("Recurso nao encontrado");
        detalhe.setType(URI.create("https://ordemsync.inf.ufg.br/erros/recurso-nao-encontrado"));
        detalhe.setProperty("instante", Instant.now().toString());
        return detalhe;
    }

    /**
     * Converte {@link ConflitoNegocioException} em resposta HTTP 409 com {@link ProblemDetail}.
     *
     * @param ex excecao de conflito de regra de negocio
     * @return detalhamento do erro no formato RFC 9457
     */
    @ExceptionHandler(ConflitoNegocioException.class)
    public ProblemDetail tratarConflito(ConflitoNegocioException ex) {
        ProblemDetail detalhe = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detalhe.setTitle("Conflito de regra de negocio");
        detalhe.setType(URI.create("https://ordemsync.inf.ufg.br/erros/conflito-negocio"));
        detalhe.setProperty("instante", Instant.now().toString());
        return detalhe;
    }

    /**
     * Converte falhas de validacao Bean Validation ({@code @Valid}) em HTTP 400 com lista de campos invalidos.
     *
     * @param ex excecao lancada pelo Spring MVC ao validar o corpo da requisicao
     * @return detalhamento do erro contendo o mapa {@code erros} por campo
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail tratarValidacaoArgumentos(MethodArgumentNotValidException ex) {
        ProblemDetail detalhe = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Um ou mais campos da requisicao sao invalidos.");
        detalhe.setTitle("Dados de entrada invalidos");
        detalhe.setType(URI.create("https://ordemsync.inf.ufg.br/erros/validacao"));

        Map<String, String> erros = new LinkedHashMap<>();
        for (FieldError erroCampo : ex.getBindingResult().getFieldErrors()) {
            erros.put(erroCampo.getField(), erroCampo.getDefaultMessage());
        }
        detalhe.setProperty("erros", erros);
        detalhe.setProperty("instante", Instant.now().toString());
        return detalhe;
    }

    /**
     * Converte violacoes de restricoes em parametros de consulta/caminho em HTTP 400.
     *
     * @param ex excecao de violacao de restricao Jakarta Validation
     * @return detalhamento do erro no formato RFC 9457
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail tratarViolacaoRestricao(ConstraintViolationException ex) {
        ProblemDetail detalhe = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        detalhe.setTitle("Violacao de restricao de validacao");
        detalhe.setType(URI.create("https://ordemsync.inf.ufg.br/erros/validacao"));
        detalhe.setProperty("instante", Instant.now().toString());
        return detalhe;
    }

    /**
     * Converte argumentos ilegais de regra de negocio em HTTP 400.
     *
     * @param ex excecao de argumento invalido
     * @return detalhamento do erro no formato RFC 9457
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail tratarArgumentoInvalido(IllegalArgumentException ex) {
        ProblemDetail detalhe = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        detalhe.setTitle("Requisicao invalida");
        detalhe.setType(URI.create("https://ordemsync.inf.ufg.br/erros/requisicao-invalida"));
        detalhe.setProperty("instante", Instant.now().toString());
        return detalhe;
    }
}
