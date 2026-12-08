package br.com.vertice.carteira.carteira;

import br.com.vertice.carteira.acao.Mercado;
import br.com.vertice.carteira.acao.Moeda;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class CarteiraDtos {

  private CarteiraDtos() {}

  public record CarteiraRequest(
      @NotBlank @Size(max = 80) String nome, @NotNull @Positive Long corretoraId) {}

  public record AtualizarCarteiraRequest(@NotBlank @Size(max = 80) String nome) {}

  public record CarteiraResponse(
      Long id,
      String nome,
      Long usuarioId,
      Long corretoraId,
      String corretoraNome,
      OffsetDateTime criadoEm,
      OffsetDateTime atualizadoEm) {

    public static CarteiraResponse de(Carteira c) {
      String corretora =
          c.getCorretora().getNomeFantasia() != null
                  && !c.getCorretora().getNomeFantasia().isBlank()
              ? c.getCorretora().getNomeFantasia()
              : c.getCorretora().getRazaoSocial();
      return new CarteiraResponse(
          c.getId(),
          c.getNome(),
          c.getUsuario().getId(),
          c.getCorretora().getId(),
          corretora,
          c.getCriadoEm(),
          c.getAtualizadoEm());
    }
  }

  public record PosicaoResponse(
      Long carteiraId,
      Long acaoId,
      String ticker,
      String nomeEmpresa,
      Mercado mercado,
      Moeda moeda,
      BigDecimal quantidade,
      BigDecimal cotacaoAtual,
      OffsetDateTime cotacaoEm,
      BigDecimal precoMedio,
      BigDecimal valorInvestidoAtual,
      BigDecimal valorAtual,
      BigDecimal valorAtualEmBrl,
      BigDecimal taxaUsdBrl,
      BigDecimal valorTotalComprado,
      BigDecimal valorTotalVendido,
      BigDecimal precoMedioVenda,
      BigDecimal lucroRealizado,
      BigDecimal lucroNaoRealizado,
      BigDecimal lucroTotal,
      BigDecimal rentabilidadePercentual) {}

  public record ResumoMoeda(
      Moeda moeda,
      BigDecimal valorAtual,
      BigDecimal valorInvestidoAtual,
      BigDecimal valorTotalComprado,
      BigDecimal valorTotalVendido,
      BigDecimal lucroRealizado,
      BigDecimal lucroNaoRealizado,
      BigDecimal lucroTotal) {}

  public record CarteiraResumoResponse(
      Long carteiraId,
      String nome,
      String corretoraNome,
      int quantidadeAtivos,
      List<ResumoMoeda> resumosPorMoeda,
      BigDecimal patrimonioTotalBrl,
      BigDecimal lucroTotalBrl,
      BigDecimal taxaUsdBrl,
      String fonteTaxa) {}
}
