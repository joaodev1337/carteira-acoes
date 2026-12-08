package br.com.vertice.carteira.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

/** Contratos de entrada e saída do módulo de usuários (nunca expõe a entidade nem o hash). */
public final class UsuarioDtos {

  private UsuarioDtos() {}

  public record UsuarioResponse(
      Long id,
      String nome,
      String email,
      Papel papel,
      boolean ativo,
      OffsetDateTime criadoEm,
      OffsetDateTime atualizadoEm) {

    public static UsuarioResponse de(Usuario u) {
      return new UsuarioResponse(
          u.getId(),
          u.getNome(),
          u.getEmail(),
          u.getPapel(),
          u.isAtivo(),
          u.getCriadoEm(),
          u.getAtualizadoEm());
    }
  }

  public record UsuarioCreateRequest(
      @NotBlank @Size(max = 100) String nome,
      @NotBlank @Email @Size(max = 255) String email,
      @NotBlank @Pattern(regexp = PoliticaSenha.REGEX, message = PoliticaSenha.MENSAGEM)
          String senha,
      Papel papel) {}

  public record UsuarioUpdateRequest(
      @NotBlank @Size(max = 100) String nome,
      @NotBlank @Email @Size(max = 255) String email,
      @NotNull Boolean ativo) {}

  public record DefinirSenhaRequest(
      @NotBlank @Pattern(regexp = PoliticaSenha.REGEX, message = PoliticaSenha.MENSAGEM)
          String novaSenha) {}

  public record AlterarPapelRequest(@NotNull Papel papel) {}
}
