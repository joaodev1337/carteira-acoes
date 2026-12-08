package br.com.vertice.carteira.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Normaliza a paginação: tamanho entre 1 e 100 e ordenação padrão quando o cliente não informa
 * (Módulo 13 — listagens sempre paginadas e com teto).
 */
public final class Paginas {

  public static final int TAMANHO_MAXIMO = 100;

  private Paginas() {}

  public static Pageable normalizar(Pageable pageable, Sort ordemPadrao) {
    if (pageable == null || pageable.isUnpaged()) {
      return PageRequest.of(0, 20, ordemPadrao);
    }
    int tamanho = Math.min(Math.max(pageable.getPageSize(), 1), TAMANHO_MAXIMO);
    Sort ordem = pageable.getSort().isSorted() ? pageable.getSort() : ordemPadrao;
    return PageRequest.of(Math.max(pageable.getPageNumber(), 0), tamanho, ordem);
  }
}
