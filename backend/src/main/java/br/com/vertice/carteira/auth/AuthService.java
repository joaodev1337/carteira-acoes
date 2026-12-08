package br.com.vertice.carteira.auth;

import br.com.vertice.carteira.auth.AuthDtos.AlterarSenhaRequest;
import br.com.vertice.carteira.auth.AuthDtos.CadastroRequest;
import br.com.vertice.carteira.auth.AuthDtos.LoginRequest;
import br.com.vertice.carteira.auth.AuthDtos.MeResponse;
import br.com.vertice.carteira.auth.AuthDtos.TokenResponse;
import br.com.vertice.carteira.common.ApiException;
import br.com.vertice.carteira.security.LimitadorLogin;
import br.com.vertice.carteira.security.TokenService;
import br.com.vertice.carteira.security.TokenService.TokenEmitido;
import br.com.vertice.carteira.security.UsuarioAtual;
import br.com.vertice.carteira.usuario.Papel;
import br.com.vertice.carteira.usuario.Usuario;
import br.com.vertice.carteira.usuario.UsuarioDtos.UsuarioResponse;
import br.com.vertice.carteira.usuario.UsuarioRepository;
import br.com.vertice.carteira.usuario.UsuarioService;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Login, auto-cadastro de investidor e troca da própria senha. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

  static final String CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos.";

  /** Hash fixo usado quando o e-mail não existe, para o tempo de resposta não revelar contas. */
  private static final String HASH_FALSO =
      new BCryptPasswordEncoder(12).encode(java.util.UUID.randomUUID().toString());

  private final UsuarioRepository usuarios;
  private final UsuarioService usuarioService;
  private final PasswordEncoder passwordEncoder;
  private final TokenService tokenService;
  private final LimitadorLogin limitador;
  private final UsuarioAtual usuarioAtual;
  private final MeterRegistry metricas;

  @Transactional(readOnly = true)
  public TokenResponse login(LoginRequest request) {
    String email = UsuarioService.normalizarEmail(request.email());
    limitador.verificar(email);
    Usuario usuario = usuarios.findByEmailIgnoreCase(email).orElse(null);
    String hash = usuario == null ? HASH_FALSO : usuario.getSenhaHash();
    boolean senhaConfere = passwordEncoder.matches(request.senha(), hash);
    if (usuario == null || !senhaConfere) {
      limitador.registrarFalha(email);
      registrarTentativa("falha");
      throw ApiException.naoAutorizado("CREDENCIAIS_INVALIDAS", CREDENCIAIS_INVALIDAS);
    }
    if (!usuario.isAtivo()) {
      registrarTentativa("inativo");
      throw ApiException.proibido(
          "USUARIO_INATIVO", "Sua conta está desativada. Procure o administrador.");
    }
    limitador.registrarSucesso(email);
    registrarTentativa("sucesso");
    log.atInfo()
        .setMessage("login_realizado")
        .addKeyValue("usuario.id", usuario.getId())
        .addKeyValue("usuario.papel", usuario.getPapel())
        .log();
    TokenEmitido emitido = tokenService.emitir(usuario);
    return new TokenResponse(
        emitido.token(),
        "Bearer",
        emitido.expiraEmSegundos(),
        usuario.getPapel(),
        usuario.getNome());
  }

  @Transactional
  public UsuarioResponse cadastrar(CadastroRequest request) {
    // Auto-cadastro SEMPRE cria investidor (USER): ninguém vira ADMIN pelo cadastro público.
    return UsuarioResponse.de(
        usuarioService.registrar(request.nome(), request.email(), request.senha(), Papel.USER));
  }

  @Transactional
  public void alterarSenha(AlterarSenhaRequest request) {
    Usuario usuario = usuarioAtual.obter();
    if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaHash())) {
      throw ApiException.regraNegocio("SENHA_ATUAL_INCORRETA", "A senha atual não confere.");
    }
    usuario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
  }

  @Transactional(readOnly = true)
  public MeResponse me() {
    Usuario u = usuarioAtual.obter();
    return new MeResponse(u.getId(), u.getNome(), u.getEmail(), u.getPapel());
  }

  private void registrarTentativa(String resultado) {
    metricas.counter("carteira.login.tentativas", "resultado", resultado).increment();
  }
}
