package br.com.vertice.carteira.cotacao;

import br.com.vertice.carteira.acao.Mercado;
import br.com.vertice.carteira.common.ApiException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Consulta a cotação percorrendo os provedores reais que atendem o mercado (Brapi para a B3, Twelve
 * Data para os EUA). O simulador só entra quando os provedores reais estão <b>indisponíveis</b> —
 * nunca para inventar um ticker que o provedor real disse não existir.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CotacaoService {

  private final List<ProvedorCotacao> provedores;

  public Cotacao consultar(String ticker, Mercado mercado) {
    boolean houveFalha = false;
    boolean consultouReal = false;
    for (ProvedorCotacao provedor : provedores) {
      if (provedor instanceof SimuladorProvedor || !provedor.atende(mercado)) {
        continue;
      }
      consultouReal = true;
      try {
        Optional<Cotacao> cotacao = provedor.consultar(ticker);
        if (cotacao.isPresent()) {
          return cotacao.get();
        }
      } catch (RuntimeException e) {
        houveFalha = true;
        log.atWarn()
            .setMessage("provedor_cotacao_indisponivel")
            .addKeyValue("provedor", provedor.nome())
            .addKeyValue("acao.ticker", ticker)
            .log();
      }
    }
    if (houveFalha || !consultouReal) {
      Optional<Cotacao> reserva =
          provedores.stream()
              .filter(SimuladorProvedor.class::isInstance)
              .findFirst()
              .flatMap(p -> p.consultar(ticker));
      if (reserva.isPresent()) {
        return reserva.get();
      }
      throw ApiException.servicoExterno(
          "COTACAO_INDISPONIVEL",
          "Não foi possível consultar a cotação de "
              + ticker
              + " agora. Verifique o ticker ou configure BRAPI_TOKEN / TWELVE_DATA_API_KEY.");
    }
    throw ApiException.naoEncontrado(
        "TICKER_NAO_ENCONTRADO", "Ticker não encontrado no mercado " + mercado + ".");
  }
}
