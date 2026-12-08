package br.com.vertice.carteira.cotacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import br.com.vertice.carteira.integracao.BrapiClient;
import br.com.vertice.carteira.integracao.MonitorIntegracoes;
import br.com.vertice.carteira.integracao.PtaxClient;
import br.com.vertice.carteira.integracao.TwelveDataClient;
import feign.FeignException;
import feign.Request;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Provedores de cotação (Brapi, Twelve Data) e câmbio PTAX: casos de borda")
class ProvedoresDeCotacaoTest {

  private final MonitorIntegracoes monitor = new MonitorIntegracoes(new SimpleMeterRegistry());

  private static FeignException.NotFound naoEncontrado() {
    Request req =
        Request.create(Request.HttpMethod.GET, "/x", Map.of(), null, StandardCharsets.UTF_8, null);
    return new FeignException.NotFound("404", req, null, Map.of());
  }

  private static TwelveDataClient.Cotacao erroTwelve(Integer codigo) {
    return new TwelveDataClient.Cotacao(
        null, null, null, null, null, null, codigo, "error", "mensagem");
  }

  @Test
  void brapiUsaONomeLongoEAHoraDaCotacaoEEnviaOToken() {
    BrapiClient client = mock(BrapiClient.class);
    OffsetDateTime quando = OffsetDateTime.parse("2026-12-07T21:00:00Z");
    given(client.cotacao("PETR4", "meu-token"))
        .willReturn(
            new BrapiClient.Resposta(
                List.of(
                    new BrapiClient.Resultado(
                        "PETR4",
                        "PETROBRAS PN",
                        "Petróleo Brasileiro S.A.",
                        "BRL",
                        new BigDecimal("42.18"),
                        quando))));

    Cotacao c = new BrapiProvedor(client, monitor, "meu-token").consultar("PETR4").orElseThrow();

    assertThat(c.nomeEmpresa()).isEqualTo("Petróleo Brasileiro S.A.");
    assertThat(c.preco()).isEqualByComparingTo("42.18");
    assertThat(c.dataHora()).isEqualTo(quando);
    assertThat(c.fonte()).isEqualTo("BRAPI");
  }

  @Test
  void brapiComNomeLongoEmBrancoUsaONomeCurto() {
    BrapiClient client = mock(BrapiClient.class);
    given(client.cotacao(anyString(), any()))
        .willReturn(
            new BrapiClient.Resposta(
                List.of(
                    new BrapiClient.Resultado("X", "Curto", " ", "BRL", BigDecimal.ONE, null))));

    assertThat(new BrapiProvedor(client, monitor, null).consultar("X").orElseThrow().nomeEmpresa())
        .isEqualTo("Curto");
  }

  @Test
  void brapiTickerInexistenteOuSemResultadosDevolveVazio() {
    BrapiClient client = mock(BrapiClient.class);
    BrapiProvedor provedor = new BrapiProvedor(client, monitor, null);

    given(client.cotacao(eq("XXXX9"), any())).willThrow(naoEncontrado());
    assertThat(provedor.consultar("XXXX9")).isEmpty();

    given(client.cotacao(eq("Y"), any())).willReturn(new BrapiClient.Resposta(null));
    assertThat(provedor.consultar("Y")).isEmpty();

    given(client.cotacao(eq("Z"), any()))
        .willReturn(
            new BrapiClient.Resposta(
                List.of(
                    new BrapiClient.Resultado("Z", "Z", null, "BRL", new BigDecimal("-1"), null))));
    assertThat(provedor.consultar("Z")).isEmpty();
    assertThat(provedor.atende(br.com.vertice.carteira.acao.Mercado.BRASIL)).isTrue();
  }

  @Test
  void twelveDataUsaOTimestampDaCotacao() {
    TwelveDataClient client = mock(TwelveDataClient.class);
    given(client.cotacao("AAPL", "chave"))
        .willReturn(
            new TwelveDataClient.Cotacao(
                "AAPL", "Apple Inc", "USD", "234.50", null, 1765141200L, null, null, null));

    Cotacao c = new TwelveDataProvedor(client, monitor, "chave").consultar("AAPL").orElseThrow();

    assertThat(c.preco()).isEqualByComparingTo("234.50");
    assertThat(c.dataHora().toInstant()).isEqualTo(Instant.ofEpochSecond(1765141200L));
    assertThat(c.fonte()).isEqualTo("TWELVE_DATA");
  }

  @Test
  void twelveDataSimboloInexistenteDevolveVazio() {
    TwelveDataClient client = mock(TwelveDataClient.class);
    TwelveDataProvedor provedor = new TwelveDataProvedor(client, monitor, "chave");

    given(client.cotacao("A", "chave")).willReturn(erroTwelve(404));
    assertThat(provedor.consultar("A")).isEmpty();

    given(client.cotacao("B", "chave")).willReturn(erroTwelve(400));
    assertThat(provedor.consultar("B")).isEmpty();

    given(client.cotacao("C", "chave")).willThrow(naoEncontrado());
    assertThat(provedor.consultar("C")).isEmpty();

    given(client.cotacao("D", "chave"))
        .willReturn(
            new TwelveDataClient.Cotacao("D", "D", "USD", null, null, null, null, "ok", null));
    assertThat(provedor.consultar("D")).isEmpty();
  }

  @Test
  void twelveDataComLimiteEstouradoOuErroSemCodigoFalhaParaTentarOutraFonte() {
    TwelveDataClient client = mock(TwelveDataClient.class);
    TwelveDataProvedor provedor = new TwelveDataProvedor(client, monitor, "chave");

    given(client.cotacao("A", "chave")).willReturn(erroTwelve(429));
    assertThatThrownBy(() -> provedor.consultar("A"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("429");

    given(client.cotacao("B", "chave")).willReturn(erroTwelve(null));
    assertThatThrownBy(() -> provedor.consultar("B")).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void ptaxSemListaOuSemCotacaoValidaUsaATaxaDeReserva() {
    PtaxClient client = mock(PtaxClient.class);
    Clock relogio = Clock.fixed(Instant.parse("2026-12-07T15:00:00Z"), ZoneId.of("UTC"));
    CambioService cambio = new CambioService(client, monitor, new BigDecimal("5.50"), relogio);

    given(client.cotacoesNoPeriodo(any())).willReturn(new PtaxClient.Resposta(null));
    assertThat(cambio.usdBrl().fonte()).isEqualTo("RESERVA");

    given(client.cotacoesNoPeriodo(any()))
        .willReturn(
            new PtaxClient.Resposta(
                List.of(
                    new PtaxClient.Cotacao(new BigDecimal("5.1"), null, "2026-12-04 13:00:00"),
                    new PtaxClient.Cotacao(new BigDecimal("5.1"), new BigDecimal("5.2"), null))));
    CambioService.TaxaCambio taxa = cambio.usdBrl();
    assertThat(taxa.fonte()).isEqualTo("RESERVA");
    assertThat(taxa.valor()).isEqualByComparingTo("5.50");
  }
}
