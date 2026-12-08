package br.com.vertice.carteira.operacao;

import br.com.vertice.carteira.acao.Acao;
import br.com.vertice.carteira.carteira.Carteira;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Compra ou venda registrada em uma carteira. Imutável depois de gravada. */
@Entity
@Table(name = "operacoes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Operacao {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "carteira_id")
  private Carteira carteira;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "acao_id")
  private Acao acao;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private TipoOperacao tipo;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal quantidade;

  @Column(name = "preco_unitario", nullable = false, precision = 19, scale = 4)
  private BigDecimal precoUnitario;

  @Column(name = "valor_bruto", nullable = false, precision = 19, scale = 4)
  private BigDecimal valorBruto;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal corretagem;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal impostos;

  @Column(name = "outros_custos", nullable = false, precision = 19, scale = 4)
  private BigDecimal outrosCustos;

  @Column(name = "valor_liquido", nullable = false, precision = 19, scale = 4)
  private BigDecimal valorLiquido;

  @Column(name = "executada_em", nullable = false)
  private OffsetDateTime executadaEm;

  @Column(name = "criado_em", nullable = false, updatable = false)
  private OffsetDateTime criadoEm;

  private Operacao(Builder b) {
    this.carteira = b.carteira;
    this.acao = b.acao;
    this.tipo = b.tipo;
    this.quantidade = b.quantidade;
    this.precoUnitario = b.precoUnitario;
    this.corretagem = zeroSeNulo(b.corretagem);
    this.impostos = zeroSeNulo(b.impostos);
    this.outrosCustos = zeroSeNulo(b.outrosCustos);
    this.valorBruto = quantidade.multiply(precoUnitario).setScale(4, RoundingMode.HALF_UP);
    BigDecimal custos = corretagem.add(impostos).add(outrosCustos);
    // Compra: o investidor desembolsa bruto + custos. Venda: recebe bruto − custos.
    this.valorLiquido =
        tipo == TipoOperacao.COMPRA ? valorBruto.add(custos) : valorBruto.subtract(custos);
    this.executadaEm = b.executadaEm == null ? OffsetDateTime.now(ZoneOffset.UTC) : b.executadaEm;
  }

  public static Builder builder() {
    return new Builder();
  }

  public BigDecimal custos() {
    return corretagem.add(impostos).add(outrosCustos);
  }

  @PrePersist
  void aoCriar() {
    criadoEm = OffsetDateTime.now(ZoneOffset.UTC);
  }

  private static BigDecimal zeroSeNulo(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  /** Builder (padrão de projeto) para montar a operação com custos opcionais. */
  public static final class Builder {
    private Carteira carteira;
    private Acao acao;
    private TipoOperacao tipo;
    private BigDecimal quantidade;
    private BigDecimal precoUnitario;
    private BigDecimal corretagem;
    private BigDecimal impostos;
    private BigDecimal outrosCustos;
    private OffsetDateTime executadaEm;

    public Builder carteira(Carteira v) {
      carteira = v;
      return this;
    }

    public Builder acao(Acao v) {
      acao = v;
      return this;
    }

    public Builder tipo(TipoOperacao v) {
      tipo = v;
      return this;
    }

    public Builder quantidade(BigDecimal v) {
      quantidade = v;
      return this;
    }

    public Builder precoUnitario(BigDecimal v) {
      precoUnitario = v;
      return this;
    }

    public Builder corretagem(BigDecimal v) {
      corretagem = v;
      return this;
    }

    public Builder impostos(BigDecimal v) {
      impostos = v;
      return this;
    }

    public Builder outrosCustos(BigDecimal v) {
      outrosCustos = v;
      return this;
    }

    public Builder executadaEm(OffsetDateTime v) {
      executadaEm = v;
      return this;
    }

    public Operacao build() {
      return new Operacao(this);
    }
  }
}
