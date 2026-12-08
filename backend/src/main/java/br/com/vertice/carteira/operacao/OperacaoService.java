package br.com.vertice.carteira.operacao;

import br.com.vertice.carteira.acao.Acao;
import br.com.vertice.carteira.acao.AcaoService;
import br.com.vertice.carteira.carteira.CalculadoraPosicao;
import br.com.vertice.carteira.carteira.Carteira;
import br.com.vertice.carteira.carteira.CarteiraService;
import br.com.vertice.carteira.carteira.Posicao;
import br.com.vertice.carteira.carteira.PosicaoRepository;
import br.com.vertice.carteira.common.ApiException;
import br.com.vertice.carteira.common.Paginas;
import br.com.vertice.carteira.cotacao.CotacaoService;
import br.com.vertice.carteira.operacao.OperacaoDtos.OperacaoRequest;
import br.com.vertice.carteira.operacao.OperacaoDtos.OperacaoResponse;
import br.com.vertice.carteira.security.UsuarioAtual;
import io.micrometer.core.instrument.MeterRegistry;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registro de compras e vendas e histórico de operações. */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperacaoService {

  private final OperacaoRepository repository;
  private final PosicaoRepository posicaoRepository;
  private final CarteiraService carteiraService;
  private final AcaoService acaoService;
  private final CotacaoService cotacaoService;
  private final UsuarioAtual usuarioAtual;
  private final MeterRegistry metricas;

  @Transactional
  public OperacaoResponse comprar(OperacaoRequest request) {
    Carteira carteira = carteiraService.obterDoDono(request.carteiraId());
    Acao acao = acaoService.obterEntidade(request.acaoId());
    Posicao posicao =
        posicaoRepository
            .findByCarteiraIdAndAcaoId(carteira.getId(), acao.getId())
            .orElseGet(() -> new Posicao(carteira, acao));
    posicao.adicionar(request.quantidade());
    posicaoRepository.save(posicao);
    return registrar(carteira, acao, TipoOperacao.COMPRA, request);
  }

  @Transactional
  public OperacaoResponse vender(OperacaoRequest request) {
    Carteira carteira = carteiraService.obterDoDono(request.carteiraId());
    Acao acao = acaoService.obterEntidade(request.acaoId());
    Posicao posicao =
        posicaoRepository
            .findByCarteiraIdAndAcaoId(carteira.getId(), acao.getId())
            .orElseThrow(
                () ->
                    ApiException.regraNegocio(
                        "QUANTIDADE_INSUFICIENTE", "A carteira não possui esta ação."));
    if (posicao.getQuantidade().compareTo(request.quantidade()) < 0) {
      throw ApiException.regraNegocio(
          "QUANTIDADE_INSUFICIENTE",
          "Quantidade insuficiente: a carteira possui "
              + posicao.getQuantidade().stripTrailingZeros().toPlainString()
              + " ações.");
    }
    posicao.remover(request.quantidade());
    posicaoRepository.save(posicao);
    return registrar(carteira, acao, TipoOperacao.VENDA, request);
  }

  @Transactional(readOnly = true)
  public OperacaoResponse buscar(Long id) {
    Operacao op =
        repository
            .buscarComDetalhes(id)
            .orElseThrow(
                () ->
                    ApiException.naoEncontrado(
                        "OPERACAO_NAO_ENCONTRADA", "Operação não encontrada."));
    carteiraService.obterParaLeitura(op.getCarteira().getId()); // valida acesso
    return OperacaoResponse.de(op);
  }

  /**
   * Histórico da carteira, mais recentes primeiro, com o preço médio de compra no momento de cada
   * operação e o resultado de cada venda.
   */
  @Transactional(readOnly = true)
  public Page<OperacaoResponse> historicoDaCarteira(Long carteiraId, Pageable pageable) {
    carteiraService.obterParaLeitura(carteiraId);
    Map<Long, CalculadoraPosicao.Acumulador> porAcao = new HashMap<>();
    List<OperacaoResponse> respostas = new ArrayList<>();
    for (Operacao op : repository.cronologiaDaCarteira(carteiraId)) {
      CalculadoraPosicao.Acumulador acc =
          porAcao.computeIfAbsent(op.getAcao().getId(), k -> new CalculadoraPosicao.Acumulador());
      BigDecimal precoMedioAntes = acc.precoMedio();
      BigDecimal resultado = acc.aplicar(op);
      BigDecimal precoMedio =
          op.getTipo() == TipoOperacao.VENDA ? precoMedioAntes : acc.precoMedio();
      respostas.add(OperacaoResponse.de(op, precoMedio, resultado));
    }
    Collections.reverse(respostas);
    Pageable p = Paginas.normalizar(pageable, Sort.unsorted());
    int inicio = (int) Math.min(p.getOffset(), respostas.size());
    int fim = Math.min(inicio + p.getPageSize(), respostas.size());
    return new PageImpl<>(respostas.subList(inicio, fim), p, respostas.size());
  }

  /** Todas as operações do usuário autenticado (todas as carteiras). */
  @Transactional(readOnly = true)
  public Page<OperacaoResponse> doUsuario(TipoOperacao tipo, Pageable pageable) {
    Pageable p =
        Paginas.normalizar(
            pageable,
            Sort.by(Sort.Direction.DESC, "executadaEm").and(Sort.by(Sort.Direction.DESC, "id")));
    return repository.doUsuario(usuarioAtual.id(), tipo, p).map(OperacaoResponse::de);
  }

  private OperacaoResponse registrar(
      Carteira carteira, Acao acao, TipoOperacao tipo, OperacaoRequest request) {
    BigDecimal preco = request.precoUnitario() != null ? request.precoUnitario() : precoAtual(acao);
    Operacao op =
        repository.save(
            Operacao.builder()
                .carteira(carteira)
                .acao(acao)
                .tipo(tipo)
                .quantidade(request.quantidade())
                .precoUnitario(preco)
                .corretagem(request.corretagem())
                .impostos(request.impostos())
                .outrosCustos(request.outrosCustos())
                .executadaEm(request.executadaEm())
                .build());
    metricas.counter("carteira.operacoes.registradas", "tipo", tipo.name()).increment();
    log.atInfo()
        .setMessage("operacao_registrada")
        .addKeyValue("operacao.id", op.getId())
        .addKeyValue("operacao.tipo", tipo)
        .addKeyValue("carteira.id", carteira.getId())
        .addKeyValue("acao.ticker", acao.getTicker())
        .log();
    return OperacaoResponse.de(op);
  }

  private BigDecimal precoAtual(Acao acao) {
    if (acao.getCotacaoAtual() != null && acao.getCotacaoAtual().signum() > 0) {
      return acao.getCotacaoAtual();
    }
    return cotacaoService.consultar(acao.getTicker(), acao.getMercado()).preco();
  }
}
