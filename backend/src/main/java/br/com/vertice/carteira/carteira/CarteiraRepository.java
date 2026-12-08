package br.com.vertice.carteira.carteira;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CarteiraRepository extends JpaRepository<Carteira, Long> {

  @EntityGraph(attributePaths = {"corretora", "usuario"})
  Page<Carteira> findByUsuarioId(Long usuarioId, Pageable pageable);

  @EntityGraph(attributePaths = {"corretora", "usuario"})
  Optional<Carteira> findWithDetalhesById(Long id);

  boolean existsByCorretoraId(Long corretoraId);

  long countByUsuarioId(Long usuarioId);
}
