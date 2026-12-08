package br.com.vertice.carteira.corretora;

import br.com.vertice.carteira.common.ApiException;

/** Normalização e validação de CNPJ (14 dígitos e dígitos verificadores). */
public final class Cnpj {

  public static final String REGEX = "(?:\\d{14}|\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2})";

  private static final int[] PESOS_1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
  private static final int[] PESOS_2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

  private Cnpj() {}

  public static String somenteDigitos(String valor) {
    return valor == null ? "" : valor.replaceAll("\\D", "");
  }

  /** Devolve o CNPJ só com dígitos ou lança 400 se for inválido. */
  public static String normalizar(String valor) {
    String digitos = somenteDigitos(valor);
    if (!valido(digitos)) {
      throw ApiException.requisicaoInvalida("CNPJ_INVALIDO", "CNPJ inválido.");
    }
    return digitos;
  }

  public static boolean valido(String digitos) {
    if (digitos == null || !digitos.matches("\\d{14}") || digitos.chars().distinct().count() == 1) {
      return false;
    }
    return digito(digitos, PESOS_1) == digitos.charAt(12) - '0'
        && digito(digitos, PESOS_2) == digitos.charAt(13) - '0';
  }

  public static String formatar(String digitos) {
    if (digitos == null || digitos.length() != 14) {
      return digitos;
    }
    return digitos.replaceFirst("(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})", "$1.$2.$3/$4-$5");
  }

  private static int digito(String digitos, int[] pesos) {
    int soma = 0;
    for (int i = 0; i < pesos.length; i++) {
      soma += (digitos.charAt(i) - '0') * pesos[i];
    }
    int resto = soma % 11;
    return resto < 2 ? 0 : 11 - resto;
  }
}
