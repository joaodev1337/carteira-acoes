package br.com.vertice.carteira.operacao;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OperacaoRepository extends JpaRepository<Operacao, Long> {

  boolean existsByCarteiraId(Long carteiraId);

  boolean existsByAcaoId(Long acaoId);

  /** Todas as operações da carteira em ordem cronológica, já com a ação (evita N+1). */
  @Query(
      """
      select o from Operacao o join fetch o.acao
      where o.carteira.id = :carteiraId
      order by o.executadaEm asc, o.id asc
      """)
  List<Operacao> cronologiaDaCarteira(@Param("carteiraId") Long carteiraId);

  @Query(
      """
      select o from Operacao o join fetch o.acao join fetch o.carteira c
      where o.id = :id
      """)
  Optional<Operacao> buscarComDetalhes(@Param("id") Long id);

  @Query(
      value =
          """
          select o from Operacao o join fetch o.acao join fetch o.carteira c
          where c.usuario.id = :usuarioId
            and (:tipo is null or o.tipo = :tipo)
          """,
      countQuery =
          """
          select count(o) from Operacao o
          where o.carteira.usuario.id = :usuarioId
            and (:tipo is null or o.tipo = :tipo)
          """)
  Page<Operacao> doUsuario(
      @Param("usuarioId") Long usuarioId, @Param("tipo") TipoOperacao tipo, Pageable pageable);
}
