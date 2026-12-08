package br.com.vertice.carteira.carteira;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.vertice.carteira.operacao.Operacao;
import br.com.vertice.carteira.operacao.TipoOperacao;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Calculadora de posição — custo médio ponderado")
class CalculadoraPosicaoTest {

  private static Operacao op(TipoOperacao tipo, String qtd, String preco, String custos) {
    return Operacao.builder()
        .tipo(tipo)
        .quantidade(new BigDecimal(qtd))
        .precoUnitario(new BigDecimal(preco))
        .corretagem(custos == null ? null : new BigDecimal(custos))
        .build();
  }

  @Test
  void semOperacoesTudoZerado() {
    var r = CalculadoraPosicao.calcular(List.of(), new BigDecimal("10"));
    assertThat(r.quantidade()).isZero();
    assertThat(r.precoMedio()).isZero();
    assertThat(r.valorAtual()).isZero();
    assertThat(r.precoMedioVenda()).isNull();
  }

  @Test
  void precoMedioIncluiOsCustosDaCompra() {
    var r =
        CalculadoraPosicao.calcular(
            List.of(
                op(TipoOperacao.COMPRA, "100", "10.00", "5.00"),
                op(TipoOperacao.COMPRA, "100", "12.00", "5.00")),
            new BigDecimal("11"));
    // (1005 + 1205) / 200 = 11,05
    assertThat(r.precoMedio()).isEqualByComparingTo("11.05");
    assertThat(r.valorInvestidoAtual()).isEqualByComparingTo("2210");
    assertThat(r.valorTotalComprado()).isEqualByComparingTo("2200");
    assertThat(r.lucroNaoRealizado()).isEqualByComparingTo("-10");
  }

  @Test
  void vendaRealizaLucroSemMudarOPrecoMedio() {
    var r =
        CalculadoraPosicao.calcular(
            List.of(
                op(TipoOperacao.COMPRA, "10", "20.00", null),
                op(TipoOperacao.VENDA, "4", "25.00", "2.00")),
            new BigDecimal("30"));
    // receita líquida 98 − custo baixado 80 = 18
    assertThat(r.lucroRealizado()).isEqualByComparingTo("18");
    assertThat(r.precoMedio()).isEqualByComparingTo("20");
    assertThat(r.quantidade()).isEqualByComparingTo("6");
    assertThat(r.precoMedioVenda()).isEqualByComparingTo("25");
    assertThat(r.valorTotalVendido()).isEqualByComparingTo("100");
    // 6 × 30 − 120 = 60 ; total 78
    assertThat(r.lucroNaoRealizado()).isEqualByComparingTo("60");
    assertThat(r.lucroTotal()).isEqualByComparingTo("78");
  }

  @Test
  void vendaTotalZeraOCustoEmCarteira() {
    var r =
        CalculadoraPosicao.calcular(
            List.of(
                op(TipoOperacao.COMPRA, "3", "10.00", "1.00"),
                op(TipoOperacao.VENDA, "3", "9.00", null)),
            new BigDecimal("50"));
    assertThat(r.quantidade()).isZero();
    assertThat(r.valorInvestidoAtual()).isZero();
    assertThat(r.lucroRealizado()).isEqualByComparingTo("-4");
    assertThat(r.lucroNaoRealizado()).isZero();
  }

  @Test
  void semCotacaoNaoCalculaValoresDeMercado() {
    var r = CalculadoraPosicao.calcular(List.of(op(TipoOperacao.COMPRA, "1", "10", null)), null);
    assertThat(r.valorAtual()).isNull();
    assertThat(r.lucroNaoRealizado()).isNull();
    assertThat(r.lucroTotal()).isNull();
  }

  @Test
  void operacaoCalculaValoresBrutoELiquido() {
    Operacao compra = op(TipoOperacao.COMPRA, "10", "5.00", "2.50");
    Operacao venda = op(TipoOperacao.VENDA, "10", "5.00", "2.50");
    assertThat(compra.getValorBruto()).isEqualByComparingTo("50");
    assertThat(compra.getValorLiquido()).isEqualByComparingTo("52.50");
    assertThat(venda.getValorLiquido()).isEqualByComparingTo("47.50");
    assertThat(compra.custos()).isEqualByComparingTo("2.50");
    assertThat(compra.getImpostos()).isZero();
    assertThat(compra.getExecutadaEm()).isNotNull();
  }
}
