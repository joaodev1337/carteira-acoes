package br.com.vertice.carteira.security;

import br.com.vertice.carteira.common.ApiException;
import br.com.vertice.carteira.usuario.Usuario;
import br.com.vertice.carteira.usuario.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/** Acesso ao usuário autenticado da requisição atual. */
@Component
@RequiredArgsConstructor
public class UsuarioAtual {

  private final UsuarioRepository usuarios;

  public Long id() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth instanceof JwtAuthenticationToken jwtAuth
        && jwtAuth.getToken().getClaim(TokenService.CLAIM_USUARIO_ID) instanceof Number numero) {
      return numero.longValue();
    }
    throw ApiException.naoAutorizado("NAO_AUTENTICADO", "Usuário não autenticado.");
  }

  public Usuario obter() {
    return usuarios
        .findById(id())
        .orElseThrow(
            () -> ApiException.naoAutorizado("NAO_AUTENTICADO", "Usuário não autenticado."));
  }
}
