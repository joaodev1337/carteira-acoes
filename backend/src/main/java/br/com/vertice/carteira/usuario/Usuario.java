package br.com.vertice.carteira.usuario;

import br.com.vertice.carteira.common.EntidadeAuditavel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Usuario extends EntidadeAuditavel {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 100)
  private String nome;

  @Column(nullable = false, unique = true)
  private String email;

  @Column(name = "senha_hash", nullable = false, length = 100)
  private String senhaHash;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private Papel papel = Papel.USER;

  @Column(nullable = false)
  private boolean ativo = true;

  public Usuario(String nome, String email, String senhaHash, Papel papel) {
    this.nome = nome;
    this.email = email;
    this.senhaHash = senhaHash;
    this.papel = papel;
  }

  public boolean isAdmin() {
    return papel == Papel.ADMIN;
  }
}
