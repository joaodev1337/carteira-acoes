package br.com.vertice.carteira.acao;

import br.com.vertice.carteira.acao.AcaoDtos.AcaoRequest;
import br.com.vertice.carteira.acao.AcaoDtos.AcaoResponse;
import br.com.vertice.carteira.acao.AcaoDtos.AtualizacaoCotacoesResponse;
import br.com.vertice.carteira.acao.AcaoDtos.HistoricoCotacaoResponse;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/acoes")
@RequiredArgsConstructor
@Tag(name = "Ações", description = "Catálogo de ações e cotações")
@SecurityRequirement(name = "bearer")
public class AcaoController {

  private final AcaoService service;

  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Cadastra uma ação pelo ticker (ADMIN) — consulta Brapi/Twelve Data")
  public ResponseEntity<AcaoResponse> criar(@Valid @RequestBody AcaoRequest request) {
    AcaoResponse criada = service.criar(request);
    return ResponseEntity.created(URI.create("/api/acoes/" + criada.id())).body(criada);
  }

  @GetMapping
  @Operation(summary = "Lista o catálogo com busca e filtro por mercado")
  public Page<AcaoResponse> listar(
      @RequestParam(required = false) String busca,
      @RequestParam(required = false) Mercado mercado,
      Pageable pageable) {
    return service.listar(busca, mercado, pageable);
  }

  @GetMapping("/{id}")
  public AcaoResponse buscar(@PathVariable Long id) {
    return service.buscar(id);
  }

  @GetMapping("/ticker/{ticker}")
  @Operation(summary = "Consulta um ticker (cadastrado ou, informando o mercado, no provedor)")
  public AcaoResponse porTicker(
      @PathVariable String ticker, @RequestParam(required = false) Mercado mercado) {
    return service.consultarTicker(ticker, mercado);
  }

  @GetMapping("/{id}/historico")
  @Operation(summary = "Histórico de cotações da ação (mais recentes primeiro)")
  public Page<HistoricoCotacaoResponse> historico(@PathVariable Long id, Pageable pageable) {
    return service.historico(id, pageable);
  }

  @PostMapping("/{id}/cotacao")
  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Atualiza a cotação de uma ação (ADMIN)")
  public AcaoResponse atualizarCotacao(@PathVariable Long id) {
    return service.atualizarCotacao(id);
  }

  @PostMapping("/atualizar-cotacoes")
  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Atualiza as cotações de todo o catálogo (ADMIN)")
  public AtualizacaoCotacoesResponse atualizarTodas() {
    return service.atualizarTodas();
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  @Operation(summary = "Exclui uma ação sem operações vinculadas (ADMIN)")
  public ResponseEntity<Void> excluir(@PathVariable Long id) {
    service.excluir(id);
    return ResponseEntity.noContent().build();
  }
}
