package br.com.vertice.carteira.common;

import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Converte exceções em {@link ProblemDetail} (RFC 9457) sem expor pilha de erro nem detalhes
 * internos (Módulo 11 — vazamento de informação).
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(ApiException.class)
  public ProblemDetail negocio(ApiException ex) {
    return problema(ex.getStatus(), ex.getCodigo(), ex.getMessage());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ProblemDetail validacao(MethodArgumentNotValidException ex) {
    Map<String, String> campos = new LinkedHashMap<>();
    ex.getBindingResult()
        .getFieldErrors()
        .forEach(erro -> campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));
    ProblemDetail pd =
        problema(HttpStatus.BAD_REQUEST, "DADOS_INVALIDOS", "Há campos inválidos na requisição.");
    pd.setProperty("campos", campos);
    return pd;
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ProblemDetail validacaoParametro(ConstraintViolationException ex) {
    return problema(HttpStatus.BAD_REQUEST, "DADOS_INVALIDOS", "Parâmetro inválido.");
  }

  @ExceptionHandler({
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class
  })
  public ProblemDetail corpoInvalido(Exception ex) {
    return problema(
        HttpStatus.BAD_REQUEST,
        "REQUISICAO_MALFORMADA",
        "Corpo ou parâmetro da requisição inválido.");
  }

  @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class})
  public ProblemDetail acessoNegado(Exception ex) {
    return problema(
        HttpStatus.FORBIDDEN, "ACESSO_NEGADO", "Você não tem permissão para acessar este recurso.");
  }

  @ExceptionHandler(OptimisticLockingFailureException.class)
  public ProblemDetail concorrencia(OptimisticLockingFailureException ex) {
    return problema(
        HttpStatus.CONFLICT,
        "CONFLITO_CONCORRENCIA",
        "A posição foi alterada por outra operação. Tente novamente.");
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ProblemDetail integridade(DataIntegrityViolationException ex) {
    return problema(
        HttpStatus.CONFLICT, "VIOLACAO_INTEGRIDADE", "A operação viola uma regra de integridade.");
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ProblemDetail rotaInexistente(NoResourceFoundException ex) {
    return problema(HttpStatus.NOT_FOUND, "RECURSO_NAO_ENCONTRADO", "Recurso não encontrado.");
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ProblemDetail metodo(HttpRequestMethodNotSupportedException ex) {
    return problema(
        HttpStatus.METHOD_NOT_ALLOWED, "METODO_NAO_SUPORTADO", "Método HTTP não suportado.");
  }

  @ExceptionHandler(Exception.class)
  public ProblemDetail inesperado(Exception ex) {
    log.atError().setMessage("erro_inesperado").setCause(ex).log();
    return problema(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "ERRO_INTERNO",
        "Ocorreu um erro inesperado no servidor.");
  }

  static ProblemDetail problema(HttpStatus status, String codigo, String mensagem) {
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, mensagem);
    pd.setTitle(status.getReasonPhrase());
    pd.setType(URI.create("about:blank"));
    pd.setProperty("codigo", codigo);
    pd.setProperty("timestamp", OffsetDateTime.now());
    return pd;
  }
}
