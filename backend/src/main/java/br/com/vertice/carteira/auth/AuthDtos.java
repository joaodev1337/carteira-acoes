package br.com.vertice.carteira.auth;

import br.com.vertice.carteira.usuario.Papel;
import br.com.vertice.carteira.usuario.PoliticaSenha;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

  private AuthDtos() {}

  public record LoginRequest(
      @NotBlank @Email @Size(max = 255) String email, @NotBlank @Size(max = 72) String senha) {

    @Override
    public String toString() {
      return "LoginRequest[email=" + email + ", senha=***]"; // nunca logar a senha
    }
  }

  public record CadastroRequest(
      @NotBlank @Size(max = 100) String nome,
      @NotBlank @Email @Size(max = 255) String email,
      @NotBlank @Pattern(regexp = PoliticaSenha.REGEX, message = PoliticaSenha.MENSAGEM)
          String senha) {

    @Override
    public String toString() {
      return "CadastroRequest[nome=" + nome + ", email=" + email + ", senha=***]";
    }
  }

  public record AlterarSenhaRequest(
      @NotBlank String senhaAtual,
      @NotBlank @Pattern(regexp = PoliticaSenha.REGEX, message = PoliticaSenha.MENSAGEM)
          String novaSenha) {

    @Override
    public String toString() {
      return "AlterarSenhaRequest[***]";
    }
  }

  public record TokenResponse(String token, String tipo, long expiraEm, Papel papel, String nome) {}

  public record MeResponse(Long id, String nome, String email, Papel papel) {}
}
