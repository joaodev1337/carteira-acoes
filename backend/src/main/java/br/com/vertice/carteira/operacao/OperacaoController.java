package br.com.vertice.carteira.operacao;

import br.com.vertice.carteira.operacao.OperacaoDtos.OperacaoRequest;
import br.com.vertice.carteira.operacao.OperacaoDtos.OperacaoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/operacoes")
@RequiredArgsConstructor
@Tag(name = "Operações", description = "Compra e venda de ações")
@SecurityRequirement(name = "bearer")
public class OperacaoController {

  private final OperacaoService service;

  @PostMapping("/compras")
  @Operation(summary = "Registra uma compra (sem preço = cotação atual)")
  public ResponseEntity<OperacaoResponse> comprar(@Valid @RequestBody OperacaoRequest request) {
    OperacaoResponse op = service.comprar(request);
    return ResponseEntity.created(URI.create("/api/operacoes/" + op.id())).body(op);
  }

  @PostMapping("/vendas")
  @Operation(summary = "Registra uma venda (valida a quantidade em carteira)")
  public ResponseEntity<OperacaoResponse> vender(@Valid @RequestBody OperacaoRequest request) {
    OperacaoResponse op = service.vender(request);
    return ResponseEntity.created(URI.create("/api/operacoes/" + op.id())).body(op);
  }

  @GetMapping
  @Operation(summary = "Operações de todas as carteiras do usuário")
  public Page<OperacaoResponse> minhas(
      @RequestParam(required = false) TipoOperacao tipo, Pageable pageable) {
    return service.doUsuario(tipo, pageable);
  }

  @GetMapping("/{id}")
  public OperacaoResponse buscar(@PathVariable Long id) {
    return service.buscar(id);
  }

  @GetMapping("/carteiras/{carteiraId}")
  @Operation(summary = "Histórico da carteira com preço médio e resultado das vendas")
  public Page<OperacaoResponse> historico(@PathVariable Long carteiraId, Pageable pageable) {
    return service.historicoDaCarteira(carteiraId, pageable);
  }
}
