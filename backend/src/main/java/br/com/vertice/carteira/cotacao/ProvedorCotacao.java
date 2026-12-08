package br.com.vertice.carteira.cotacao;

import br.com.vertice.carteira.acao.Mercado;
import java.util.Optional;

/**
 * Estratégia de consulta de cotação (padrão Strategy + cadeia de alternativas). Devolve vazio
 * quando o ticker não existe no provedor; lança exceção quando o provedor está indisponível.
 */
public interface ProvedorCotacao {

  String nome();

  boolean atende(Mercado mercado);

  Optional<Cotacao> consultar(String ticker);
}
