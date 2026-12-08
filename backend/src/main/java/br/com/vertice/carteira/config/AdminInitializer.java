package br.com.vertice.carteira.config;

import br.com.vertice.carteira.usuario.Papel;
import br.com.vertice.carteira.usuario.PoliticaSenha;
import br.com.vertice.carteira.usuario.Usuario;
import br.com.vertice.carteira.usuario.UsuarioRepository;
import br.com.vertice.carteira.usuario.UsuarioService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Garante um administrador inicial a partir de APP_ADMIN_EMAIL / APP_ADMIN_SENHA. Não há senha
 * padrão no código de produção: sem as variáveis, nenhum admin é criado.
 */
@Slf4j
@Component
@Order(1)
public class AdminInitializer implements ApplicationRunner {

  private final UsuarioRepository usuarios;
  private final PasswordEncoder encoder;
  private final String email;
  private final String senha;
  private final String nome;

  public AdminInitializer(
      UsuarioRepository usuarios,
      PasswordEncoder encoder,
      @Value("${app.admin.email:}") String email,
      @Value("${app.admin.senha:}") String senha,
      @Value("${app.admin.nome:Administrador}") String nome) {
    this.usuarios = usuarios;
    this.encoder = encoder;
    this.email = email;
    this.senha = senha;
    this.nome = nome;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (email == null || email.isBlank() || senha == null || senha.isBlank()) {
      log.atWarn().setMessage("admin_inicial_nao_configurado").log();
      return;
    }
    String emailNormalizado = UsuarioService.normalizarEmail(email);
    if (usuarios.existsByEmailIgnoreCase(emailNormalizado)) {
      return;
    }
    if (!PoliticaSenha.valida(senha)) {
      throw new IllegalStateException("APP_ADMIN_SENHA não atende à política de senha forte.");
    }
    usuarios.save(new Usuario(nome, emailNormalizado, encoder.encode(senha), Papel.ADMIN));
    log.atInfo().setMessage("admin_inicial_criado").log();
  }
}
