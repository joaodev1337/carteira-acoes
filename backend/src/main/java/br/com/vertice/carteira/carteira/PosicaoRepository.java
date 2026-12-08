package br.com.vertice.carteira.carteira;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PosicaoRepository extends JpaRepository<Posicao, Long> {

  Optional<Posicao> findByCarteiraIdAndAcaoId(Long carteiraId, Long acaoId);

  boolean existsByCarteiraId(Long carteiraId);

  boolean existsByAcaoId(Long acaoId);
}
