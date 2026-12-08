package br.com.vertice.carteira.corretora;

import br.com.vertice.carteira.corretora.CorretoraDtos.CorretoraCvmResponse;
import br.com.vertice.carteira.corretora.CorretoraDtos.CorretoraRequest;
import br.com.vertice.carteira.corretora.CorretoraDtos.CorretoraResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/corretoras")
@RequiredArgsConstructor
@Tag(name = "Corretoras", description = "Corretoras validadas na CVM")
@SecurityRequirement(name = "bearer")
public class CorretoraController {

  private final CorretoraService service;

  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Cadastra corretora pelo CNPJ (ADMIN) — valida na CVM e na Receita")
  public ResponseEntity<CorretoraResponse> criar(@Valid @RequestBody CorretoraRequest request) {
    CorretoraResponse criada = service.criar(request);
    return ResponseEntity.created(URI.create("/api/corretoras/" + criada.id())).body(criada);
  }

  @GetMapping
  @Operation(summary = "Lista corretoras cadastradas")
  public Page<CorretoraResponse> listar(
      @RequestParam(required = false) String busca, Pageable pageable) {
    return service.listar(busca, pageable);
  }

  @GetMapping("/{id}")
  public CorretoraResponse buscar(@PathVariable Long id) {
    return service.buscar(id);
  }

  @GetMapping("/cnpj/{cnpj}")
  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Consulta um CNPJ nas fontes externas sem cadastrar (ADMIN)")
  public CorretoraResponse consultarCnpj(@PathVariable String cnpj) {
    return service.consultarCnpj(cnpj);
  }

  @GetMapping("/cvm")
  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Busca no cadastro de corretoras da CVM (ADMIN)")
  public List<CorretoraCvmResponse> buscarNaCvm(@RequestParam(required = false) String busca) {
    return service.buscarNaCvm(busca);
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Exclui corretora sem carteiras (ADMIN)")
  public ResponseEntity<Void> excluir(@PathVariable Long id) {
    service.excluir(id);
    return ResponseEntity.noContent().build();
  }
}
