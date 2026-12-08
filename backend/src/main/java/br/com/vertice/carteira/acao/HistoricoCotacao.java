package br.com.vertice.carteira.acao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "historico_cotacoes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HistoricoCotacao {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "acao_id")
  private Acao acao;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal preco;

  @Column(length = 30)
  private String fonte;

  @Column(name = "registrado_em", nullable = false)
  private OffsetDateTime registradoEm;

  public HistoricoCotacao(Acao acao, BigDecimal preco, String fonte, OffsetDateTime registradoEm) {
    this.acao = acao;
    this.preco = preco;
    this.fonte = fonte;
    this.registradoEm = registradoEm;
  }
}
