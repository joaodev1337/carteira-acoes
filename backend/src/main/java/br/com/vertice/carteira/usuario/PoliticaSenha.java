package br.com.vertice.carteira.usuario;

/**
 * Política de senha forte (Módulo 11): 8 a 72 caracteres (limite do BCrypt), com letra maiúscula,
 * minúscula, número e caractere especial.
 */
public final class PoliticaSenha {

  public static final String REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$";

  public static final String MENSAGEM =
      "A senha deve ter de 8 a 72 caracteres, com letra maiúscula, minúscula, número e símbolo.";

  private PoliticaSenha() {}

  public static boolean valida(String senha) {
    return senha != null && senha.matches(REGEX);
  }
}
