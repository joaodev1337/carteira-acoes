package br.com.vertice.carteira.acao;

import br.com.vertice.carteira.cotacao.CambioService.TaxaCambio;
import br.com.vertice.carteira.cotacao.Cotacao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;

public final class AcaoDtos {

  public static final String REGEX_TICKER = "[A-Za-z0-9][A-Za-z0-9.-]{0,14}";

  private AcaoDtos() {}

  public record AcaoRequest(
      @NotBlank
          @Pattern(
              regexp = REGEX_TICKER,
              message = "Ticker deve ter de 1 a 15 letras, números, pontos ou hífens.")
          String ticker,
      @NotNull Mercado mercado) {}

  public record AcaoResponse(
      Long id,
      String ticker,
      String nomeEmpresa,
      Mercado mercado,
      Moeda moeda,
      BigDecimal cotacaoAtual,
      OffsetDateTime cotacaoEm,
      String fonteCotacao,
      BigDecimal cotacaoEmBrl,
      BigDecimal taxaUsdBrl,
      OffsetDateTime taxaUsdBrlEm,
      OffsetDateTime criadoEm,
      OffsetDateTime atualizadoEm) {

    public static AcaoResponse de(Acao a, TaxaCambio taxa) {
      Conversao c = Conversao.de(a.getMoeda(), a.getCotacaoAtual(), taxa);
      return new AcaoResponse(
          a.getId(),
          a.getTicker(),
          a.getNomeEmpresa(),
          a.getMercado(),
          a.getMoeda(),
          a.getCotacaoAtual(),
          a.getCotacaoEm(),
          a.getFonteCotacao(),
          c.valorBrl(),
          c.taxa(),
          c.taxaEm(),
          a.getCriadoEm(),
          a.getAtualizadoEm());
    }

    /** Pré-visualização de um ticker ainda não cadastrado (sem id). */
    public static AcaoResponse previa(Cotacao cot, Mercado mercado, TaxaCambio taxa) {
      Conversao c = Conversao.de(mercado.moeda(), cot.preco(), taxa);
      return new AcaoResponse(
          null,
          cot.ticker(),
          cot.nomeEmpresa(),
          mercado,
          mercado.moeda(),
          cot.preco(),
          cot.dataHora(),
          cot.fonte(),
          c.valorBrl(),
          c.taxa(),
          c.taxaEm(),
          null,
          null);
    }
  }

  public record HistoricoCotacaoResponse(
      Long id, BigDecimal preco, String fonte, OffsetDateTime registradoEm) {

    public static HistoricoCotacaoResponse de(HistoricoCotacao h) {
      return new HistoricoCotacaoResponse(
          h.getId(), h.getPreco(), h.getFonte(), h.getRegistradoEm());
    }
  }

  public record AtualizacaoCotacoesResponse(
      int total, int atualizadas, int falhas, OffsetDateTime dataHora) {}

  /** Conversão de valores em USD para BRL; BRL passa direto. */
  public record Conversao(BigDecimal valorBrl, BigDecimal taxa, OffsetDateTime taxaEm) {

    public static Conversao de(Moeda moeda, BigDecimal valor, TaxaCambio taxa) {
      if (valor == null) {
        return new Conversao(null, null, null);
      }
      if (moeda == Moeda.BRL || taxa == null) {
        return new Conversao(valor, null, null);
      }
      return new Conversao(
          valor.multiply(taxa.valor()).setScale(4, RoundingMode.HALF_UP),
          taxa.valor(),
          taxa.dataHora());
    }
  }
}
