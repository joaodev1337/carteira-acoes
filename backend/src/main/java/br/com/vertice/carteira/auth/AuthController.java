package br.com.vertice.carteira.auth;

import br.com.vertice.carteira.auth.AuthDtos.AlterarSenhaRequest;
import br.com.vertice.carteira.auth.AuthDtos.CadastroRequest;
import br.com.vertice.carteira.auth.AuthDtos.LoginRequest;
import br.com.vertice.carteira.auth.AuthDtos.MeResponse;
import br.com.vertice.carteira.auth.AuthDtos.TokenResponse;
import br.com.vertice.carteira.usuario.UsuarioDtos.UsuarioResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação")
public class AuthController {

  private final AuthService service;

  @PostMapping("/login")
  @Operation(summary = "Autentica e devolve o JWT")
  public TokenResponse login(@Valid @RequestBody LoginRequest request) {
    return service.login(request);
  }

  @PostMapping("/cadastro")
  @Operation(summary = "Cadastro público de investidor (papel USER)")
  public ResponseEntity<UsuarioResponse> cadastrar(@Valid @RequestBody CadastroRequest request) {
    UsuarioResponse criado = service.cadastrar(request);
    return ResponseEntity.created(URI.create("/api/usuarios/" + criado.id())).body(criado);
  }

  @PutMapping("/senha")
  @SecurityRequirement(name = "bearer")
  @Operation(summary = "Altera a senha do próprio usuário")
  public ResponseEntity<Void> alterarSenha(@Valid @RequestBody AlterarSenhaRequest request) {
    service.alterarSenha(request);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/me")
  @SecurityRequirement(name = "bearer")
  @Operation(summary = "Dados do usuário autenticado (validado no servidor)")
  public MeResponse me() {
    return service.me();
  }
}
