package br.com.vertice.carteira.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;

/** Escreve um {@link ProblemDetail} direto na resposta (usado pelos filtros de segurança). */
public final class ProblemaHttp {

  private ProblemaHttp() {}

  public static void escrever(
      HttpServletResponse response,
      ObjectMapper mapper,
      HttpStatus status,
      String codigo,
      String mensagem)
      throws IOException {
    ProblemDetail pd = GlobalExceptionHandler.problema(status, codigo, mensagem);
    response.setStatus(status.value());
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    mapper.writeValue(response.getOutputStream(), pd);
  }
}
