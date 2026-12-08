package br.com.vertice.carteira.acao;

/** Mercado onde a ação é negociada; cada mercado tem uma moeda fixa. */
public enum Mercado {
  BRASIL(Moeda.BRL),
  EUA(Moeda.USD);

  private final Moeda moeda;

  Mercado(Moeda moeda) {
    this.moeda = moeda;
  }

  public Moeda moeda() {
    return moeda;
  }
}
