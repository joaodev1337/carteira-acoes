package br.com.vertice.carteira.acao;

import br.com.vertice.carteira.common.EntidadeAuditavel;
import br.com.vertice.carteira.cotacao.Cotacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "acoes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Acao extends EntidadeAuditavel {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 20)
  private String ticker;

  @Column(name = "nome_empresa", nullable = false)
  private String nomeEmpresa;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private Mercado mercado;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 3)
  private Moeda moeda;

  @Column(name = "cotacao_atual", precision = 19, scale = 4)
  private BigDecimal cotacaoAtual;

  @Column(name = "cotacao_em")
  private OffsetDateTime cotacaoEm;

  @Column(name = "fonte_cotacao", length = 30)
  private String fonteCotacao;

  public Acao(String ticker, String nomeEmpresa, Mercado mercado) {
    this.ticker = ticker;
    this.nomeEmpresa = nomeEmpresa;
    this.mercado = mercado;
    this.moeda = mercado.moeda();
  }

  public void aplicarCotacao(Cotacao cotacao) {
    this.cotacaoAtual = cotacao.preco();
    this.cotacaoEm = cotacao.dataHora();
    this.fonteCotacao = cotacao.fonte();
    if (cotacao.nomeEmpresa() != null && !cotacao.nomeEmpresa().isBlank()) {
      this.nomeEmpresa = cotacao.nomeEmpresa();
    }
  }
}
