package br.com.vertice.carteira.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Erro de negócio com status HTTP e código estável que o frontend pode interpretar. */
@Getter
public class ApiException extends RuntimeException {

  private final HttpStatus status;
  private final String codigo;

  public ApiException(HttpStatus status, String codigo, String mensagem) {
    super(mensagem);
    this.status = status;
    this.codigo = codigo;
  }

  public static ApiException naoEncontrado(String codigo, String mensagem) {
    return new ApiException(HttpStatus.NOT_FOUND, codigo, mensagem);
  }

  public static ApiException conflito(String codigo, String mensagem) {
    return new ApiException(HttpStatus.CONFLICT, codigo, mensagem);
  }

  public static ApiException requisicaoInvalida(String codigo, String mensagem) {
    return new ApiException(HttpStatus.BAD_REQUEST, codigo, mensagem);
  }

  public static ApiException regraNegocio(String codigo, String mensagem) {
    return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, codigo, mensagem);
  }

  public static ApiException naoAutorizado(String codigo, String mensagem) {
    return new ApiException(HttpStatus.UNAUTHORIZED, codigo, mensagem);
  }

  public static ApiException proibido(String codigo, String mensagem) {
    return new ApiException(HttpStatus.FORBIDDEN, codigo, mensagem);
  }

  public static ApiException muitasRequisicoes(String codigo, String mensagem) {
    return new ApiException(HttpStatus.TOO_MANY_REQUESTS, codigo, mensagem);
  }

  public static ApiException servicoExterno(String codigo, String mensagem) {
    return new ApiException(HttpStatus.BAD_GATEWAY, codigo, mensagem);
  }
}
