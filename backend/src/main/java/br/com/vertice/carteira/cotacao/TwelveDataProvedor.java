package br.com.vertice.carteira.cotacao;

import br.com.vertice.carteira.acao.Mercado;
import br.com.vertice.carteira.integracao.MonitorIntegracoes;
import br.com.vertice.carteira.integracao.TwelveDataClient;
import feign.FeignException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Cotações dos EUA pela Twelve Data. */
@Component
@Order(20)
public class TwelveDataProvedor implements ProvedorCotacao {

  private final TwelveDataClient client;
  private final MonitorIntegracoes monitor;
  private final String chave;

  public TwelveDataProvedor(
      TwelveDataClient client,
      MonitorIntegracoes monitor,
      @Value("${integracoes.twelve-data.api-key:demo}") String chave) {
    this.client = client;
    this.monitor = monitor;
    this.chave = chave;
  }

  @Override
  public String nome() {
    return "TWELVE_DATA";
  }

  @Override
  public boolean atende(Mercado mercado) {
    return mercado == Mercado.EUA;
  }

  @Override
  public Optional<Cotacao> consultar(String ticker) {
    TwelveDataClient.Cotacao c;
    try {
      c = monitor.executar("twelve-data", () -> client.cotacao(ticker, chave));
    } catch (FeignException.NotFound | FeignException.BadRequest e) {
      return Optional.empty();
    }
    if (c != null && "error".equalsIgnoreCase(c.status())) {
      if (c.code() != null && (c.code() == 400 || c.code() == 404)) {
        return Optional.empty(); // símbolo inexistente
      }
      throw new IllegalStateException("Twelve Data indisponível (código " + c.code() + ")");
    }
    if (c == null || c.close() == null) {
      return Optional.empty();
    }
    BigDecimal preco;
    try {
      preco = new BigDecimal(c.close());
    } catch (NumberFormatException e) {
      return Optional.empty();
    }
    if (preco.signum() <= 0) {
      return Optional.empty();
    }
    OffsetDateTime quando =
        c.timestamp() != null
            ? OffsetDateTime.ofInstant(Instant.ofEpochSecond(c.timestamp()), ZoneOffset.UTC)
            : OffsetDateTime.now(ZoneOffset.UTC);
    return Optional.of(new Cotacao(ticker, c.name(), preco, quando, nome()));
  }
}
