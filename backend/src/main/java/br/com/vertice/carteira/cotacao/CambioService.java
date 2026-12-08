package br.com.vertice.carteira.cotacao;

import br.com.vertice.carteira.integracao.MonitorIntegracoes;
import br.com.vertice.carteira.integracao.PtaxClient;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * Taxa USD/BRL pela PTAX do Banco Central (última cotação de venda disponível nos últimos dias). Se
 * o BCB estiver fora do ar, usa a taxa de reserva configurada e informa a fonte.
 */
@Service
public class CambioService {

  private static final DateTimeFormatter FORMATO_PTAX = DateTimeFormatter.ofPattern("MM-dd-yyyy");
  private static final DateTimeFormatter FORMATO_RESPOSTA =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss[.SSSSSS][.SSSSS][.SSSS][.SSS][.SS][.S]");
  private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

  private final PtaxClient client;
  private final MonitorIntegracoes monitor;
  private final BigDecimal taxaReserva;
  private final Clock relogio;

  @Autowired
  public CambioService(
      PtaxClient client,
      MonitorIntegracoes monitor,
      @Value("${app.cambio.taxa-reserva:5.50}") BigDecimal taxaReserva) {
    this(client, monitor, taxaReserva, Clock.system(BRASILIA));
  }

  CambioService(
      PtaxClient client, MonitorIntegracoes monitor, BigDecimal taxaReserva, Clock relogio) {
    this.client = client;
    this.monitor = monitor;
    this.taxaReserva = taxaReserva;
    this.relogio = relogio;
  }

  @Cacheable("cambio")
  public TaxaCambio usdBrl() {
    LocalDate hoje = LocalDate.now(relogio);
    try {
      PtaxClient.Resposta resposta =
          monitor.executar(
              "ptax",
              () ->
                  client.cotacoesNoPeriodo(
                      PtaxClient.parametros(
                          hoje.minusDays(10).format(FORMATO_PTAX), hoje.format(FORMATO_PTAX))));
      if (resposta != null && resposta.value() != null) {
        return resposta.value().stream()
            .filter(c -> c.cotacaoVenda() != null && c.dataHoraCotacao() != null)
            .max(Comparator.comparing(PtaxClient.Cotacao::dataHoraCotacao))
            .map(
                c ->
                    new TaxaCambio(
                        c.cotacaoVenda(), converterData(c.dataHoraCotacao()), "PTAX_BCB"))
            .orElseGet(this::reserva);
      }
    } catch (RuntimeException e) {
      // A falha já foi medida e registrada pelo MonitorIntegracoes.
    }
    return reserva();
  }

  private TaxaCambio reserva() {
    return new TaxaCambio(taxaReserva, OffsetDateTime.now(relogio), "RESERVA");
  }

  private OffsetDateTime converterData(String texto) {
    LocalDateTime local = LocalDateTime.parse(Objects.requireNonNull(texto), FORMATO_RESPOSTA);
    return local.atZone(BRASILIA).toOffsetDateTime();
  }

  public record TaxaCambio(BigDecimal valor, OffsetDateTime dataHora, String fonte) {}
}
