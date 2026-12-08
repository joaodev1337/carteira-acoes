package br.com.vertice.carteira.acao;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoricoCotacaoRepository extends JpaRepository<HistoricoCotacao, Long> {

  Page<HistoricoCotacao> findByAcaoId(Long acaoId, Pageable pageable);
}
