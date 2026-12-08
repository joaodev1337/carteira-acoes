package br.com.vertice.carteira.carteira;

import br.com.vertice.carteira.common.EntidadeAuditavel;
import br.com.vertice.carteira.corretora.Corretora;
import br.com.vertice.carteira.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "carteiras")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Carteira extends EntidadeAuditavel {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Setter
  @Column(nullable = false, length = 80)
  private String nome;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "usuario_id")
  private Usuario usuario;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "corretora_id")
  private Corretora corretora;

  public Carteira(String nome, Usuario usuario, Corretora corretora) {
    this.nome = nome;
    this.usuario = usuario;
    this.corretora = corretora;
  }

  public boolean pertenceA(Long usuarioId) {
    return usuario.getId().equals(usuarioId);
  }
}
