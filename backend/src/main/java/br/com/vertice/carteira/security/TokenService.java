package br.com.vertice.carteira.security;

import br.com.vertice.carteira.usuario.Usuario;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Emite o JWT assinado (HS256) com identificador, e-mail e papel do usuário. */
@Service
@RequiredArgsConstructor
public class TokenService {

  public static final String CLAIM_USUARIO_ID = "uid";
  public static final String CLAIM_PAPEL = "papel";
  public static final String CLAIM_NOME = "nome";

  private final JwtEncoder encoder;
  private final JwtProperties propriedades;

  public TokenEmitido emitir(Usuario usuario) {
    Instant agora = Instant.now();
    Instant expira = agora.plus(propriedades.expiracao());
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer(propriedades.emissor())
            .issuedAt(agora)
            .expiresAt(expira)
            .subject(usuario.getEmail())
            .claim(CLAIM_USUARIO_ID, usuario.getId())
            .claim(CLAIM_PAPEL, usuario.getPapel().name())
            .claim(CLAIM_NOME, usuario.getNome())
            .build();
    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
    String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    return new TokenEmitido(token, propriedades.expiracao().toSeconds());
  }

  public record TokenEmitido(String token, long expiraEmSegundos) {}
}
