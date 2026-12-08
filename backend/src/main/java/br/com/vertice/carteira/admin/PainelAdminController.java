package br.com.vertice.carteira.admin;

import br.com.vertice.carteira.acao.AcaoRepository;
import br.com.vertice.carteira.carteira.CarteiraRepository;
import br.com.vertice.carteira.corretora.CorretoraRepository;
import br.com.vertice.carteira.operacao.OperacaoRepository;
import br.com.vertice.carteira.usuario.Papel;
import br.com.vertice.carteira.usuario.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Indicadores do painel administrativo. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Painel administrativo")
@SecurityRequirement(name = "bearer")
public class PainelAdminController {

  private final UsuarioRepository usuarios;
  private final AcaoRepository acoes;
  private final CorretoraRepository corretoras;
  private final CarteiraRepository carteiras;
  private final OperacaoRepository operacoes;

  @GetMapping("/painel")
  @Transactional(readOnly = true)
  @Operation(summary = "Totais da plataforma (ADMIN)")
  public PainelResponse painel() {
    return new PainelResponse(
        usuarios.count(),
        usuarios.countByPapelAndAtivoTrue(Papel.ADMIN),
        usuarios.countByPapelAndAtivoTrue(Papel.USER),
        acoes.count(),
        corretoras.count(),
        carteiras.count(),
        operacoes.count());
  }

  public record PainelResponse(
      long usuarios,
      long administradoresAtivos,
      long investidoresAtivos,
      long acoes,
      long corretoras,
      long carteiras,
      long operacoes) {}
}
