package br.com.vertice.carteira.security;

import br.com.vertice.carteira.usuario.Usuario;
import br.com.vertice.carteira.usuario.UsuarioRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Converte o JWT em autenticação consultando o banco a cada requisição: o papel vem do banco (não
 * do token) e usuários desativados perdem o acesso na hora, mesmo com token ainda válido.
 */
@Component
@RequiredArgsConstructor
public class UsuarioJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

  private final UsuarioRepository usuarios;

  @Override
  public AbstractAuthenticationToken convert(Jwt jwt) {
    Object claimId = jwt.getClaim(TokenService.CLAIM_USUARIO_ID);
    if (!(claimId instanceof Number numero)) {
      throw new InvalidBearerTokenException("Token sem identificação do usuário.");
    }
    Usuario usuario =
        usuarios
            .findById(numero.longValue())
            .filter(Usuario::isAtivo)
            .orElseThrow(() -> new InvalidBearerTokenException("Usuário inexistente ou inativo."));
    var autoridades = List.of(new SimpleGrantedAuthority(usuario.getPapel().authority()));
    return new JwtAuthenticationToken(jwt, autoridades, usuario.getEmail());
  }
}
