package br.com.vertice.carteira.corretora;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CorretoraRepository extends JpaRepository<Corretora, Long> {

  boolean existsByCnpj(String cnpj);

  Optional<Corretora> findByCnpj(String cnpj);

  @Query(
      """
      select c from Corretora c
      where :busca = ''
         or lower(c.razaoSocial) like lower(concat('%', :busca, '%'))
         or lower(coalesce(c.nomeFantasia, '')) like lower(concat('%', :busca, '%'))
         or c.cnpj like concat('%', :busca, '%')
      """)
  Page<Corretora> buscar(@Param("busca") String busca, Pageable pageable);
}
