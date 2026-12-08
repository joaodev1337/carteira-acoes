package br.com.vertice.carteira.carteira;

import br.com.vertice.carteira.carteira.CarteiraDtos.AtualizarCarteiraRequest;
import br.com.vertice.carteira.carteira.CarteiraDtos.CarteiraRequest;
import br.com.vertice.carteira.carteira.CarteiraDtos.CarteiraResponse;
import br.com.vertice.carteira.carteira.CarteiraDtos.CarteiraResumoResponse;
import br.com.vertice.carteira.carteira.CarteiraDtos.PosicaoResponse;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Carteiras")
@SecurityRequirement(name = "bearer")
public class CarteiraController {

  private final CarteiraService service;

  @PostMapping("/carteiras")
  @Operation(summary = "Cria uma carteira para o usuário autenticado")
  public ResponseEntity<CarteiraResponse> criar(@Valid @RequestBody CarteiraRequest request) {
    CarteiraResponse criada = service.criar(request);
    return ResponseEntity.created(URI.create("/api/carteiras/" + criada.id())).body(criada);
  }

  @GetMapping("/carteiras")
  @Operation(summary = "Lista as carteiras do usuário autenticado")
  public Page<CarteiraResponse> listar(Pageable pageable) {
    return service.listarMinhas(pageable);
  }

  @GetMapping("/carteiras/{id}")
  public CarteiraResponse buscar(@PathVariable Long id) {
    return service.buscar(id);
  }

  @PutMapping("/carteiras/{id}")
  @Operation(summary = "Renomeia a carteira (somente o dono)")
  public CarteiraResponse atualizar(
      @PathVariable Long id, @Valid @RequestBody AtualizarCarteiraRequest request) {
    return service.atualizar(id, request);
  }

  @DeleteMapping("/carteiras/{id}")
  @Operation(summary = "Exclui carteira sem operações (somente o dono)")
  public ResponseEntity<Void> excluir(@PathVariable Long id) {
    service.excluir(id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/carteiras/{id}/acoes")
  @Operation(summary = "Posições da carteira: preço médio, valor atual e lucro/prejuízo")
  public Page<PosicaoResponse> posicoes(@PathVariable Long id, Pageable pageable) {
    return service.posicoes(id, pageable);
  }

  @GetMapping("/carteiras/{id}/resumo")
  @Operation(summary = "Resumo da carteira por moeda e consolidado em BRL")
  public CarteiraResumoResponse resumo(@PathVariable Long id) {
    return service.resumo(id);
  }

  @GetMapping("/usuarios/{usuarioId}/carteiras")
  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Carteiras de um usuário (ADMIN)")
  public Page<CarteiraResponse> doUsuario(@PathVariable Long usuarioId, Pageable pageable) {
    return service.listarDoUsuario(usuarioId, pageable);
  }
}
