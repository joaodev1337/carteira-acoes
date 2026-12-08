package br.com.vertice.carteira.carteira;

import br.com.vertice.carteira.acao.Acao;
import br.com.vertice.carteira.common.EntidadeAuditavel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Quantidade atual de uma ação dentro de uma carteira (com trava otimista contra concorrência). */
@Entity
@Table(name = "posicoes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Posicao extends EntidadeAuditavel {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "carteira_id")
  private Carteira carteira;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "acao_id")
  private Acao acao;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal quantidade = BigDecimal.ZERO;

  @Version private Long versao;

  public Posicao(Carteira carteira, Acao acao) {
    this.carteira = carteira;
    this.acao = acao;
  }

  public void adicionar(BigDecimal qtd) {
    quantidade = quantidade.add(qtd);
  }

  public void remover(BigDecimal qtd) {
    if (quantidade.compareTo(qtd) < 0) {
      throw new IllegalStateException("Quantidade insuficiente");
    }
    quantidade = quantidade.subtract(qtd);
  }
}
