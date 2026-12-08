package br.com.vertice.carteira.carteira;

import br.com.vertice.carteira.operacao.Operacao;
import br.com.vertice.carteira.operacao.TipoOperacao;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Calcula a posição de uma ação pelo método do <b>custo médio ponderado</b>:
 *
 * <ul>
 *   <li>Compra: soma a quantidade e o custo (valor bruto + corretagem + impostos + outros custos).
 *   <li>Venda: baixa o custo proporcional ao preço médio do momento; o resultado realizado é a
 *       receita líquida da venda menos esse custo.
 *   <li>Não realizado: quantidade em carteira × cotação atual − custo que ainda está investido.
 * </ul>
 */
public final class CalculadoraPosicao {

  private static final int ESCALA = 8;

  private CalculadoraPosicao() {}

  public static Resultado calcular(List<Operacao> cronologia, BigDecimal cotacaoAtual) {
    Acumulador acc = new Acumulador();
    cronologia.forEach(acc::aplicar);
    return acc.resultado(cotacaoAtual);
  }

  /** Estado acumulado operação a operação (também usado para o histórico com preço médio). */
  public static final class Acumulador {
    private BigDecimal quantidade = BigDecimal.ZERO;
    private BigDecimal custoEmCarteira = BigDecimal.ZERO;
    private BigDecimal totalComprado = BigDecimal.ZERO;
    private BigDecimal totalVendido = BigDecimal.ZERO;
    private BigDecimal quantidadeVendida = BigDecimal.ZERO;
    private BigDecimal realizado = BigDecimal.ZERO;

    /** Aplica a operação e devolve o resultado da venda (null para compras). */
    public BigDecimal aplicar(Operacao op) {
      if (op.getTipo() == TipoOperacao.COMPRA) {
        quantidade = quantidade.add(op.getQuantidade());
        custoEmCarteira = custoEmCarteira.add(op.getValorLiquido());
        totalComprado = totalComprado.add(op.getValorBruto());
        return null;
      }
      boolean vendaTotal = op.getQuantidade().compareTo(quantidade) == 0;
      BigDecimal custoBaixado =
          vendaTotal ? custoEmCarteira : op.getQuantidade().multiply(precoMedio());
      quantidade = quantidade.subtract(op.getQuantidade());
      custoEmCarteira = custoEmCarteira.subtract(custoBaixado);
      totalVendido = totalVendido.add(op.getValorBruto());
      quantidadeVendida = quantidadeVendida.add(op.getQuantidade());
      BigDecimal resultado = op.getValorLiquido().subtract(custoBaixado);
      realizado = realizado.add(resultado);
      return resultado;
    }

    public BigDecimal precoMedio() {
      return dividir(custoEmCarteira, quantidade);
    }

    public Resultado resultado(BigDecimal cotacaoAtual) {
      BigDecimal precoMedioVenda =
          quantidadeVendida.signum() == 0 ? null : dividir(totalVendido, quantidadeVendida);
      BigDecimal valorAtual = cotacaoAtual == null ? null : quantidade.multiply(cotacaoAtual);
      BigDecimal naoRealizado = valorAtual == null ? null : valorAtual.subtract(custoEmCarteira);
      BigDecimal total = naoRealizado == null ? null : realizado.add(naoRealizado);
      return new Resultado(
          quantidade,
          precoMedio(),
          custoEmCarteira,
          totalComprado,
          totalVendido,
          precoMedioVenda,
          realizado,
          valorAtual,
          naoRealizado,
          total);
    }
  }

  private static BigDecimal dividir(BigDecimal a, BigDecimal b) {
    return b.signum() == 0 ? BigDecimal.ZERO : a.divide(b, ESCALA, RoundingMode.HALF_UP);
  }

  public record Resultado(
      BigDecimal quantidade,
      BigDecimal precoMedio,
      BigDecimal valorInvestidoAtual,
      BigDecimal valorTotalComprado,
      BigDecimal valorTotalVendido,
      BigDecimal precoMedioVenda,
      BigDecimal lucroRealizado,
      BigDecimal valorAtual,
      BigDecimal lucroNaoRealizado,
      BigDecimal lucroTotal) {}
}
