package br.com.vertice.carteira.operacao;

import br.com.vertice.carteira.acao.Mercado;
import br.com.vertice.carteira.acao.Moeda;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public final class OperacaoDtos {

  private OperacaoDtos() {}

  /**
   * Compra ou venda. Sem {@code precoUnitario}, usa a cotação atual da ação. Campos desconhecidos
   * são rejeitados (proteção contra mass assignment — Módulo 11).
   */
  public record OperacaoRequest(
      @NotNull @Positive Long carteiraId,
      @NotNull @Positive Long acaoId,
      @NotNull @DecimalMin("0.0001") @DecimalMax("100000000") @Digits(integer = 15, fraction = 4)
          BigDecimal quantidade,
      @DecimalMin("0.0001") @Digits(integer = 15, fraction = 4) BigDecimal precoUnitario,
      @DecimalMin("0") @Digits(integer = 15, fraction = 4) BigDecimal corretagem,
      @DecimalMin("0") @Digits(integer = 15, fraction = 4) BigDecimal impostos,
      @DecimalMin("0") @Digits(integer = 15, fraction = 4) BigDecimal outrosCustos,
      @PastOrPresent OffsetDateTime executadaEm) {}

  public record OperacaoResponse(
      Long id,
      Long carteiraId,
      String carteiraNome,
      Long acaoId,
      String ticker,
      String nomeEmpresa,
      Mercado mercado,
      Moeda moeda,
      TipoOperacao tipo,
      BigDecimal quantidade,
      BigDecimal precoUnitario,
      BigDecimal valorBruto,
      BigDecimal corretagem,
      BigDecimal impostos,
      BigDecimal outrosCustos,
      BigDecimal valorLiquido,
      BigDecimal precoMedioCompra,
      BigDecimal resultadoVenda,
      OffsetDateTime executadaEm,
      OffsetDateTime criadoEm) {

    public static OperacaoResponse de(Operacao o) {
      return de(o, null, null);
    }

    public static OperacaoResponse de(Operacao o, BigDecimal precoMedio, BigDecimal resultado) {
      return new OperacaoResponse(
          o.getId(),
          o.getCarteira().getId(),
          o.getCarteira().getNome(),
          o.getAcao().getId(),
          o.getAcao().getTicker(),
          o.getAcao().getNomeEmpresa(),
          o.getAcao().getMercado(),
          o.getAcao().getMoeda(),
          o.getTipo(),
          o.getQuantidade(),
          o.getPrecoUnitario(),
          o.getValorBruto(),
          o.getCorretagem(),
          o.getImpostos(),
          o.getOutrosCustos(),
          o.getValorLiquido(),
          precoMedio,
          resultado,
          o.getExecutadaEm(),
          o.getCriadoEm());
    }
  }
}
