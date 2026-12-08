package br.com.vertice.carteira.usuario;

import br.com.vertice.carteira.usuario.UsuarioDtos.AlterarPapelRequest;
import br.com.vertice.carteira.usuario.UsuarioDtos.DefinirSenhaRequest;
import br.com.vertice.carteira.usuario.UsuarioDtos.UsuarioCreateRequest;
import br.com.vertice.carteira.usuario.UsuarioDtos.UsuarioResponse;
import br.com.vertice.carteira.usuario.UsuarioDtos.UsuarioUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Usuários (admin)", description = "Gestão de usuários — somente ADMIN")
@SecurityRequirement(name = "bearer")
public class UsuarioController {

  private final UsuarioService service;

  @PostMapping
  @Operation(summary = "Cria um usuário (investidor ou administrador)")
  public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioCreateRequest request) {
    UsuarioResponse criado = service.criar(request);
    return ResponseEntity.created(URI.create("/api/usuarios/" + criado.id())).body(criado);
  }

  @GetMapping
  @Operation(summary = "Lista usuários com busca por nome ou e-mail")
  public Page<UsuarioResponse> listar(
      @RequestParam(required = false) String busca, Pageable pageable) {
    return service.listar(busca, pageable);
  }

  @GetMapping("/{id}")
  public UsuarioResponse buscar(@PathVariable Long id) {
    return service.buscar(id);
  }

  @PutMapping("/{id}")
  @Operation(summary = "Atualiza nome, e-mail e situação (ativo/inativo)")
  public UsuarioResponse atualizar(
      @PathVariable Long id, @Valid @RequestBody UsuarioUpdateRequest request) {
    return service.atualizar(id, request);
  }

  @PutMapping("/{id}/senha")
  @Operation(summary = "Define uma nova senha para o usuário")
  public UsuarioResponse definirSenha(
      @PathVariable Long id, @Valid @RequestBody DefinirSenhaRequest request) {
    return service.definirSenha(id, request);
  }

  @PutMapping("/{id}/papel")
  @Operation(summary = "Altera o papel (USER/ADMIN)")
  public UsuarioResponse alterarPapel(
      @PathVariable Long id, @Valid @RequestBody AlterarPapelRequest request) {
    return service.alterarPapel(id, request);
  }
}
