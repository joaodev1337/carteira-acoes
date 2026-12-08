package br.com.vertice.carteira.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.vertice.carteira.common.ApiException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class LimitadorLoginTest {

  private final AtomicReference<Instant> agora =
      new AtomicReference<>(Instant.parse("2026-12-07T10:00:00Z"));
  private final Clock relogio =
      new Clock() {
        @Override
        public ZoneOffset getZone() {
          return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
          return this;
        }

        @Override
        public Instant instant() {
          return agora.get();
        }
      };

  @Test
  void bloqueiaAposOLimiteELiberaDepoisDaJanela() {
    LimitadorLogin limitador = new LimitadorLogin(3, Duration.ofMinutes(5), relogio);
    for (int i = 0; i < 3; i++) {
      limitador.verificar("A@B.com");
      limitador.registrarFalha("a@b.com ");
    }
    assertThatThrownBy(() -> limitador.verificar("a@b.com")).isInstanceOf(ApiException.class);
    agora.set(agora.get().plus(Duration.ofMinutes(6)));
    assertThatCode(() -> limitador.verificar("a@b.com")).doesNotThrowAnyException();
  }

  @Test
  void sucessoZeraAsFalhas() {
    LimitadorLogin limitador = new LimitadorLogin(2, Duration.ofMinutes(5), relogio);
    limitador.registrarFalha("x@y.com");
    limitador.registrarFalha("x@y.com");
    limitador.registrarSucesso("x@y.com");
    assertThatCode(() -> limitador.verificar("x@y.com")).doesNotThrowAnyException();
    assertThatCode(() -> limitador.verificar(null)).doesNotThrowAnyException();
  }
}
