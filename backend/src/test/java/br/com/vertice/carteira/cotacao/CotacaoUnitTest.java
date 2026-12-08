package br.com.vertice.carteira.cotacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.mock;

import br.com.vertice.carteira.acao.Mercado;
import br.com.vertice.carteira.integracao.BrapiClient;
import br.com.vertice.carteira.integracao.MonitorIntegracoes;
import br.com.vertice.carteira.integracao.PtaxClient;
import br.com.vertice.carteira.integracao.TwelveDataClient;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class CotacaoUnitTest {

  private final SimpleMeterRegistry registro = new SimpleMeterRegistry();
  private final MonitorIntegracoes monitor = new MonitorIntegracoes(registro);
  private final Clock relogio =
      Clock.fixed(Instant.parse("2026-12-07T15:00:00Z"), ZoneId.of("UTC"));

  @Test
  void ptaxPegaACotacaoDeVendaMaisRecente() {
    PtaxClient client = mock(PtaxClient.class);
    given(client.cotacoesNoPeriodo(any()))
        .willReturn(
            new PtaxClient.Resposta(
                List.of(
                    new PtaxClient.Cotacao(
                        new BigDecimal("5.1"), new BigDecimal("5.2"), "2026-12-04 13:00:00.1"),
                    new PtaxClient.Cotacao(
                        new BigDecimal("5.0"), new BigDecimal("5.05"), "2026-12-03 13:00:00"))));
    CambioService servico = new CambioService(client, monitor, new BigDecimal("9"), relogio);
    CambioService.TaxaCambio taxa = servico.usdBrl();
    assertThat(taxa.valor()).isEqualByComparingTo("5.2");
    assertThat(taxa.fonte()).isEqualTo("PTAX_BCB");
    assertThat(taxa.dataHora().getYear()).isEqualTo(2026);
    assertThat(registro.find("carteira.integracoes.chamadas").tag("resultado", "sucesso").timer())
        .isNotNull();
  }

  @Test
  void ptaxForaDoArOuVaziaUsaATaxaDeReserva() {
    PtaxClient client = mock(PtaxClient.class);
    given(client.cotacoesNoPeriodo(any())).willThrow(new IllegalStateException("fora do ar"));
    CambioService servico = new CambioService(client, monitor, new BigDecimal("5.5"), relogio);
    assertThat(servico.usdBrl().fonte()).isEqualTo("RESERVA");
    assertThat(registro.find("carteira.integracoes.chamadas").tag("resultado", "falha").timer())
        .isNotNull();

    willReturn(new PtaxClient.Resposta(List.of())).given(client).cotacoesNoPeriodo(any());
    assertThat(servico.usdBrl().valor()).isEqualByComparingTo("5.5");
    willReturn(null).given(client).cotacoesNoPeriodo(any());
    assertThat(servico.usdBrl().fonte()).isEqualTo("RESERVA");
  }

  @Test
  void ptaxMontaOsParametrosOData() {
    assertThat(PtaxClient.parametros("12-01-2026", "12-07-2026"))
        .containsEntry("@dataInicial", "'12-01-2026'")
        .containsEntry("$format", "json");
  }

  @Test
  void simuladorEhDeterministicoESoConheceTickersDoCatalogo() {
    SimuladorProvedor simulador = new SimuladorProvedor(relogio);
    assertThat(simulador.atende(Mercado.EUA)).isTrue();
    assertThat(simulador.nome()).isEqualTo("SIMULADO");
    Cotacao a = simulador.consultar("PETR4").orElseThrow();
    Cotacao b = simulador.consultar("PETR4").orElseThrow();
    assertThat(a.preco()).isEqualByComparingTo(b.preco());
    assertThat(a.preco()).isBetween(new BigDecimal("37.0"), new BigDecimal("40.0"));
    assertThat(simulador.consultar("INVENTADA3")).isEmpty();
  }

  @Test
  void brapiIgnoraRespostaSemPreco() {
    BrapiClient client = mock(BrapiClient.class);
    BrapiProvedor provedor = new BrapiProvedor(client, monitor, " ");
    given(client.cotacao(anyString(), any())).willReturn(new BrapiClient.Resposta(List.of()));
    assertThat(provedor.consultar("X")).isEmpty();
    given(client.cotacao(anyString(), any()))
        .willReturn(
            new BrapiClient.Resposta(
                List.of(new BrapiClient.Resultado("X", "X", null, "BRL", BigDecimal.ZERO, null))));
    assertThat(provedor.consultar("X")).isEmpty();
    given(client.cotacao(anyString(), any()))
        .willReturn(
            new BrapiClient.Resposta(
                List.of(
                    new BrapiClient.Resultado("X", "Curto", null, "BRL", BigDecimal.TEN, null))));
    assertThat(provedor.consultar("X").orElseThrow().nomeEmpresa()).isEqualTo("Curto");
    given(client.cotacao(anyString(), any())).willReturn(null);
    assertThat(provedor.consultar("X")).isEmpty();
    assertThat(provedor.atende(Mercado.EUA)).isFalse();
  }

  @Test
  void twelveDataTrataPrecoInvalido() {
    TwelveDataClient client = mock(TwelveDataClient.class);
    TwelveDataProvedor provedor = new TwelveDataProvedor(client, monitor, "chave");
    given(client.cotacao(anyString(), anyString()))
        .willReturn(
            new TwelveDataClient.Cotacao("X", "X", "USD", "abc", null, null, null, null, null));
    assertThat(provedor.consultar("X")).isEmpty();
    given(client.cotacao(anyString(), anyString()))
        .willReturn(
            new TwelveDataClient.Cotacao("X", "X", "USD", "-1", null, null, null, null, null));
    assertThat(provedor.consultar("X")).isEmpty();
    given(client.cotacao(anyString(), anyString())).willReturn(null);
    assertThat(provedor.consultar("X")).isEmpty();
    assertThat(provedor.atende(Mercado.BRASIL)).isFalse();
  }
}
