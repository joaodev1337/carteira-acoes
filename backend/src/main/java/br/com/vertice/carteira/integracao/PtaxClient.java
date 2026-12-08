package br.com.vertice.carteira.integracao;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** PTAX do Banco Central (Olinda/OData) — taxa oficial USD/BRL. Datas no formato 'MM-dd-yyyy'. */
@FeignClient(name = "ptax", url = "${integracoes.ptax.url}")
public interface PtaxClient {

  @GetMapping("/CotacaoDolarPeriodo(dataInicial=@dataInicial,dataFinalCotacao=@dataFinalCotacao)")
  Resposta cotacoesNoPeriodo(@RequestParam Map<String, String> parametros);

  /**
   * Monta os parâmetros OData ({@code @dataInicial}, {@code @dataFinalCotacao}, {@code $format}).
   */
  static Map<String, String> parametros(String dataInicial, String dataFinal) {
    Map<String, String> p = new LinkedHashMap<>();
    p.put("@dataInicial", "'" + dataInicial + "'");
    p.put("@dataFinalCotacao", "'" + dataFinal + "'");
    p.put("$format", "json");
    return p;
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Resposta(List<Cotacao> value) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Cotacao(BigDecimal cotacaoCompra, BigDecimal cotacaoVenda, String dataHoraCotacao) {}
}
