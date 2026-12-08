package br.com.vertice.carteira.acao;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AcaoRepository extends JpaRepository<Acao, Long> {

  Optional<Acao> findByTickerIgnoreCase(String ticker);

  boolean existsByTickerIgnoreCase(String ticker);

  @Query(
      """
      select a from Acao a
      where (:busca = ''
             or lower(a.ticker) like lower(concat('%', :busca, '%'))
             or lower(a.nomeEmpresa) like lower(concat('%', :busca, '%')))
        and (:mercado is null or a.mercado = :mercado)
      """)
  Page<Acao> buscar(
      @Param("busca") String busca, @Param("mercado") Mercado mercado, Pageable pageable);
}
