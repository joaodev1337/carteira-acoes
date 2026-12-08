package br.com.vertice.carteira.cotacao;

import br.com.vertice.carteira.acao.Mercado;
import br.com.vertice.carteira.integracao.BrapiClient;
import br.com.vertice.carteira.integracao.MonitorIntegracoes;
import feign.FeignException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Cotações da B3 pela Brapi. */
@Component
@Order(10)
public class BrapiProvedor implements ProvedorCotacao {

  private final BrapiClient client;
  private final MonitorIntegracoes monitor;
  private final String token;

  public BrapiProvedor(
      BrapiClient client,
      MonitorIntegracoes monitor,
      @Value("${integracoes.brapi.token:}") String token) {
    this.client = client;
    this.monitor = monitor;
    this.token = token == null || token.isBlank() ? null : token;
  }

  @Override
  public String nome() {
    return "BRAPI";
  }

  @Override
  public boolean atende(Mercado mercado) {
    return mercado == Mercado.BRASIL;
  }

  @Override
  public Optional<Cotacao> consultar(String ticker) {
    BrapiClient.Resposta resposta;
    try {
      resposta = monitor.executar("brapi", () -> client.cotacao(ticker, token));
    } catch (FeignException.NotFound | FeignException.BadRequest e) {
      return Optional.empty();
    }
    if (resposta == null || resposta.results() == null || resposta.results().isEmpty()) {
      return Optional.empty();
    }
    BrapiClient.Resultado r = resposta.results().get(0);
    if (r.regularMarketPrice() == null || r.regularMarketPrice().signum() <= 0) {
      return Optional.empty();
    }
    String nome = r.longName() != null && !r.longName().isBlank() ? r.longName() : r.shortName();
    OffsetDateTime quando =
        r.regularMarketTime() != null ? r.regularMarketTime() : OffsetDateTime.now(ZoneOffset.UTC);
    return Optional.of(new Cotacao(ticker, nome, r.regularMarketPrice(), quando, nome()));
  }
}
