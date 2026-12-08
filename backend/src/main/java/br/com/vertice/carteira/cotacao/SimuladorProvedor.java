package br.com.vertice.carteira.cotacao;

import br.com.vertice.carteira.acao.Mercado;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Último recurso quando os provedores reais não respondem (sem internet ou sem chave de API). Para
 * um catálogo fixo de tickers conhecidos, gera preço determinístico com pequena variação a cada 5
 * minutos. A fonte fica registrada como {@code SIMULADO} para nunca ser confundida com cotação
 * real.
 */
@Component
@Order(1000)
@ConditionalOnProperty(name = "app.cotacoes.simulador-habilitado", havingValue = "true")
public class SimuladorProvedor implements ProvedorCotacao {

  private static final Map<String, Referencia> CONHECIDAS =
      Map.ofEntries(
          Map.entry("PETR4", new Referencia("Petróleo Brasileiro S.A. — Petrobras", "38.50")),
          Map.entry("VALE3", new Referencia("Vale S.A.", "61.20")),
          Map.entry("ITUB4", new Referencia("Itaú Unibanco Holding S.A.", "35.80")),
          Map.entry("BBDC4", new Referencia("Banco Bradesco S.A.", "15.40")),
          Map.entry("BBAS3", new Referencia("Banco do Brasil S.A.", "27.90")),
          Map.entry("WEGE3", new Referencia("WEG S.A.", "52.30")),
          Map.entry("ABEV3", new Referencia("Ambev S.A.", "13.10")),
          Map.entry("MGLU3", new Referencia("Magazine Luiza S.A.", "9.80")),
          Map.entry("AAPL", new Referencia("Apple Inc.", "228.40")),
          Map.entry("MSFT", new Referencia("Microsoft Corporation", "415.20")),
          Map.entry("GOOGL", new Referencia("Alphabet Inc.", "172.60")),
          Map.entry("AMZN", new Referencia("Amazon.com, Inc.", "186.30")),
          Map.entry("NVDA", new Referencia("NVIDIA Corporation", "121.70")),
          Map.entry("TSLA", new Referencia("Tesla, Inc.", "248.90")),
          Map.entry("BBSE3", new Referencia("BB Seguridade Participações S.A.", "34.60")),
          Map.entry("RENT3", new Referencia("Localiza Rent a Car S.A.", "41.30")),
          Map.entry("SUZB3", new Referencia("Suzano S.A.", "58.70")),
          Map.entry("PRIO3", new Referencia("PRIO S.A.", "42.10")),
          Map.entry(
              "ELET3", new Referencia("Centrais Elétricas Brasileiras S.A. — Eletrobras", "40.20")),
          Map.entry("META", new Referencia("Meta Platforms, Inc.", "565.40")),
          Map.entry("NFLX", new Referencia("Netflix, Inc.", "702.10")),
          Map.entry("KO", new Referencia("The Coca-Cola Company", "63.80")),
          Map.entry("DIS", new Referencia("The Walt Disney Company", "98.50")));

  private final Clock relogio;

  @Autowired
  public SimuladorProvedor() {
    this(Clock.systemUTC());
  }

  SimuladorProvedor(Clock relogio) {
    this.relogio = relogio;
  }

  @Override
  public String nome() {
    return "SIMULADO";
  }

  @Override
  public boolean atende(Mercado mercado) {
    return true;
  }

  @Override
  public Optional<Cotacao> consultar(String ticker) {
    Referencia ref = CONHECIDAS.get(ticker);
    if (ref == null) {
      return Optional.empty(); // só simula tickers conhecidos: nada de inventar ações
    }
    BigDecimal base = new BigDecimal(ref.preco());
    long janela = relogio.millis() / 300_000L; // muda a cada 5 minutos
    int semente = Math.floorMod((ticker + janela).hashCode(), 401) - 200; // -200..200
    BigDecimal variacao = BigDecimal.ONE.add(BigDecimal.valueOf(semente, 4)); // ±2%
    BigDecimal preco = base.multiply(variacao).setScale(2, RoundingMode.HALF_UP);
    return Optional.of(new Cotacao(ticker, ref.nome(), preco, OffsetDateTime.now(relogio), nome()));
  }

  private record Referencia(String nome, String preco) {}
}
