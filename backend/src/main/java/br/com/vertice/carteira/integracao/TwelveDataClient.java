package br.com.vertice.carteira.integracao;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Twelve Data — cotações das bolsas dos EUA (https://twelvedata.com). */
@FeignClient(name = "twelveData", url = "${integracoes.twelve-data.url}")
public interface TwelveDataClient {

  @GetMapping("/quote")
  Cotacao cotacao(@RequestParam("symbol") String simbolo, @RequestParam("apikey") String chave);

  /** Em caso de erro a API responde 200 com {@code status=error} e {@code message}. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record Cotacao(
      String symbol,
      String name,
      String currency,
      String close,
      String datetime,
      Long timestamp,
      Integer code,
      String status,
      String message) {}
}
