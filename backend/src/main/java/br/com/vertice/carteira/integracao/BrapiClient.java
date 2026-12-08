package br.com.vertice.carteira.integracao;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Brapi — cotações da B3 (https://brapi.dev). */
@FeignClient(name = "brapi", url = "${integracoes.brapi.url}")
public interface BrapiClient {

  @GetMapping("/quote/{ticker}")
  Resposta cotacao(
      @PathVariable("ticker") String ticker,
      @RequestParam(value = "token", required = false) String token);

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Resposta(List<Resultado> results) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Resultado(
      String symbol,
      String shortName,
      String longName,
      String currency,
      BigDecimal regularMarketPrice,
      OffsetDateTime regularMarketTime) {}
}
