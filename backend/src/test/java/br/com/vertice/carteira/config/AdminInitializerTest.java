package br.com.vertice.carteira.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import br.com.vertice.carteira.usuario.Usuario;
import br.com.vertice.carteira.usuario.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;

@DisplayName("Administrador inicial: só é criado com e-mail e senha forte configurados")
class AdminInitializerTest {

  private final UsuarioRepository usuarios = mock(UsuarioRepository.class);

  @SuppressWarnings("deprecation")
  private AdminInitializer inicializador(String email, String senha) {
    return new AdminInitializer(
        usuarios, NoOpPasswordEncoder.getInstance(), email, senha, "Administrador");
  }

  @Test
  void semEmailOuSemSenhaNaoCriaNinguem() {
    inicializador("", "Admin@2026").run(null);
    inicializador(null, "Admin@2026").run(null);
    inicializador("admin@x.com", " ").run(null);
    inicializador("admin@x.com", null).run(null);

    verify(usuarios, never()).save(any());
  }

  @Test
  void adminQueJaExisteNaoEDuplicado() {
    given(usuarios.existsByEmailIgnoreCase("admin@x.com")).willReturn(true);

    inicializador("  ADMIN@x.com ", "Admin@2026").run(null);

    verify(usuarios, never()).save(any());
  }

  @Test
  void senhaFracaImpedeASubidaDaAplicacao() {
    AdminInitializer fraco = inicializador("admin@x.com", "123");

    assertThatThrownBy(() -> fraco.run(null))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("política de senha");
    verify(usuarios, never()).save(any());
  }

  @Test
  void criaOAdminComEmailNormalizadoESenhaCodificada() {
    inicializador("ADMIN@X.com", "Admin@2026").run(null);

    ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
    verify(usuarios).save(salvo.capture());
    assertThat(salvo.getValue().getEmail()).isEqualTo("admin@x.com");
    assertThat(salvo.getValue().isAdmin()).isTrue();
  }
}
