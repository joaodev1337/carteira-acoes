package br.com.vertice.carteira.usuario;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

  Optional<Usuario> findByEmailIgnoreCase(String email);

  boolean existsByEmailIgnoreCase(String email);

  boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

  long countByPapelAndAtivoTrue(Papel papel);

  @Query(
      """
      select u from Usuario u
      where :busca = ''
         or lower(u.nome) like lower(concat('%', :busca, '%'))
         or lower(u.email) like lower(concat('%', :busca, '%'))
      """)
  Page<Usuario> buscar(@Param("busca") String busca, Pageable pageable);
}
