package br.com.vertice.carteira.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuração do JWT. O segredo vem de variável de ambiente e precisa de 32+ bytes (HS256). */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String segredo, String emissor, Duration expiracao) {

  public static final int TAMANHO_MINIMO_SEGREDO = 32;

  public JwtProperties {
    if (segredo == null
        || segredo.getBytes(StandardCharsets.UTF_8).length < TAMANHO_MINIMO_SEGREDO) {
      throw new IllegalStateException(
          "JWT_SECRET ausente ou curto demais: use pelo menos "
              + TAMANHO_MINIMO_SEGREDO
              + " bytes (Módulo 11 — gestão de segredos).");
    }
    if (emissor == null || emissor.isBlank()) {
      emissor = "vertice-invest";
    }
    if (expiracao == null || expiracao.isNegative() || expiracao.isZero()) {
      expiracao = Duration.ofMinutes(60);
    }
  }
}
