package br.com.vertice.carteira.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Identificador de correlação por requisição (Módulo 13): aceita {@code X-Correlation-Id} do
 * cliente (validado contra injeção em log) ou gera um novo, coloca no MDC e devolve no cabeçalho.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class CorrelationIdFilter extends OncePerRequestFilter {

  public static final String CABECALHO = "X-Correlation-Id";
  public static final String CHAVE_MDC = "correlation.id";
  private static final Pattern FORMATO_SEGURO = Pattern.compile("[A-Za-z0-9-]{8,64}");

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String recebido = request.getHeader(CABECALHO);
    String id =
        recebido != null && FORMATO_SEGURO.matcher(recebido).matches()
            ? recebido
            : UUID.randomUUID().toString();
    MDC.put(CHAVE_MDC, id);
    response.setHeader(CABECALHO, id);
    try {
      chain.doFilter(request, response);
    } finally {
      MDC.remove(CHAVE_MDC);
    }
  }
}
