package br.com.vertice.carteira.usuario;

/** Papéis de acesso: investidor comum ou administrador da plataforma. */
public enum Papel {
  USER,
  ADMIN;

  public String authority() {
    return "ROLE_" + name();
  }
}
