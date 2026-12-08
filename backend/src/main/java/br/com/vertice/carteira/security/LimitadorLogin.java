package br.com.vertice.carteira.security;

import br.com.vertice.carteira.common.ApiException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Proteção contra força bruta no login (Módulo 11 — STRIDE: Spoofing / DoS): após N falhas na
 * janela de tempo para o mesmo e-mail, novas tentativas recebem HTTP 429.
 */
@Component
public class LimitadorLogin {

  private final int maxTentativas;
  private final Duration janela;
  private final Clock relogio;
  private final Map<String, Deque<Instant>> falhas = new ConcurrentHashMap<>();

  @Autowired
  public LimitadorLogin(
      @Value("${app.login.max-tentativas:5}") int maxTentativas,
      @Value("${app.login.janela:5m}") Duration janela) {
    this(maxTentativas, janela, Clock.systemUTC());
  }

  LimitadorLogin(int maxTentativas, Duration janela, Clock relogio) {
    this.maxTentativas = maxTentativas;
    this.janela = janela;
    this.relogio = relogio;
  }

  public void verificar(String email) {
    Deque<Instant> tentativas = falhas.get(chave(email));
    if (tentativas == null) {
      return;
    }
    synchronized (tentativas) {
      descartarAntigas(tentativas);
      if (tentativas.size() >= maxTentativas) {
        throw ApiException.muitasRequisicoes(
            "MUITAS_TENTATIVAS",
            "Muitas tentativas de login. Aguarde alguns minutos e tente novamente.");
      }
    }
  }

  public void registrarFalha(String email) {
    Deque<Instant> tentativas = falhas.computeIfAbsent(chave(email), k -> new ArrayDeque<>());
    synchronized (tentativas) {
      descartarAntigas(tentativas);
      tentativas.addLast(relogio.instant());
    }
  }

  public void registrarSucesso(String email) {
    falhas.remove(chave(email));
  }

  private void descartarAntigas(Deque<Instant> tentativas) {
    Instant limite = relogio.instant().minus(janela);
    while (!tentativas.isEmpty() && tentativas.peekFirst().isBefore(limite)) {
      tentativas.pollFirst();
    }
  }

  private static String chave(String email) {
    return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
  }
}
