package br.com.vertice.carteira.acao;

import br.com.vertice.carteira.acao.AcaoDtos.AcaoRequest;
import br.com.vertice.carteira.acao.AcaoDtos.AcaoResponse;
import br.com.vertice.carteira.acao.AcaoDtos.AtualizacaoCotacoesResponse;
import br.com.vertice.carteira.acao.AcaoDtos.HistoricoCotacaoResponse;
import br.com.vertice.carteira.carteira.PosicaoRepository;
import br.com.vertice.carteira.common.ApiException;
import br.com.vertice.carteira.common.Paginas;
import br.com.vertice.carteira.cotacao.CambioService;
import br.com.vertice.carteira.cotacao.CambioService.TaxaCambio;
import br.com.vertice.carteira.cotacao.Cotacao;
import br.com.vertice.carteira.cotacao.CotacaoService;
import br.com.vertice.carteira.operacao.OperacaoRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Catálogo de ações: cadastro pelo ticker, cotações e histórico. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AcaoService {

  private final AcaoRepository repository;
  private final HistoricoCotacaoRepository historicoRepository;
  private final OperacaoRepository operacaoRepository;
  private final PosicaoRepository posicaoRepository;
  private final CotacaoService cotacaoService;
  private final CambioService cambioService;

  @Transactional
  public AcaoResponse criar(AcaoRequest request) {
    String ticker = normalizarTicker(request.ticker());
    if (repository.existsByTickerIgnoreCase(ticker)) {
      throw ApiException.conflito("TICKER_DUPLICADO", "Já existe uma ação com este ticker.");
    }
    Cotacao cotacao = cotacaoService.consultar(ticker, request.mercado());
    String nome = cotacao.nomeEmpresa() == null ? ticker : cotacao.nomeEmpresa();
    Acao acao = new Acao(ticker, nome, request.mercado());
    acao.aplicarCotacao(cotacao);
    Acao salva = repository.save(acao);
    registrarHistorico(salva, cotacao);
    log.atInfo()
        .setMessage("acao_cadastrada")
        .addKeyValue("acao.id", salva.getId())
        .addKeyValue("acao.ticker", salva.getTicker())
        .addKeyValue("cotacao.fonte", cotacao.fonte())
        .log();
    return AcaoResponse.de(salva, taxa(salva.getMoeda()));
  }

  @Transactional(readOnly = true)
  public AcaoResponse consultarTicker(String tickerInformado, Mercado mercado) {
    String ticker = normalizarTicker(tickerInformado);
    return repository
        .findByTickerIgnoreCase(ticker)
        .map(a -> AcaoResponse.de(a, taxa(a.getMoeda())))
        .orElseGet(
            () -> {
              if (mercado == null) {
                throw ApiException.requisicaoInvalida(
                    "MERCADO_OBRIGATORIO", "Informe o mercado para consultar um ticker novo.");
              }
              Cotacao c = cotacaoService.consultar(ticker, mercado);
              return AcaoResponse.previa(c, mercado, taxa(mercado.moeda()));
            });
  }

  @Transactional(readOnly = true)
  public Page<AcaoResponse> listar(String busca, Mercado mercado, Pageable pageable) {
    TaxaCambio taxa = cambioService.usdBrl();
    String termo = busca == null ? "" : busca.trim();
    return repository
        .buscar(termo, mercado, Paginas.normalizar(pageable, Sort.by("ticker")))
        .map(a -> AcaoResponse.de(a, a.getMoeda() == Moeda.USD ? taxa : null));
  }

  @Transactional(readOnly = true)
  public AcaoResponse buscar(Long id) {
    Acao acao = obterEntidade(id);
    return AcaoResponse.de(acao, taxa(acao.getMoeda()));
  }

  @Transactional
  public AcaoResponse atualizarCotacao(Long id) {
    Acao acao = obterEntidade(id);
    Cotacao cotacao = cotacaoService.consultar(acao.getTicker(), acao.getMercado());
    acao.aplicarCotacao(cotacao);
    registrarHistorico(acao, cotacao);
    return AcaoResponse.de(acao, taxa(acao.getMoeda()));
  }

  @Transactional
  public AtualizacaoCotacoesResponse atualizarTodas() {
    List<Acao> acoes = repository.findAll(Sort.by("ticker"));
    int atualizadas = 0;
    for (Acao acao : acoes) {
      try {
        Cotacao cotacao = cotacaoService.consultar(acao.getTicker(), acao.getMercado());
        acao.aplicarCotacao(cotacao);
        registrarHistorico(acao, cotacao);
        atualizadas++;
      } catch (ApiException e) {
        log.atWarn()
            .setMessage("cotacao_nao_atualizada")
            .addKeyValue("acao.ticker", acao.getTicker())
            .addKeyValue("erro.codigo", e.getCodigo())
            .log();
      }
    }
    return new AtualizacaoCotacoesResponse(
        acoes.size(), atualizadas, acoes.size() - atualizadas, OffsetDateTime.now(ZoneOffset.UTC));
  }

  @Transactional(readOnly = true)
  public Page<HistoricoCotacaoResponse> historico(Long id, Pageable pageable) {
    obterEntidade(id);
    return historicoRepository
        .findByAcaoId(
            id, Paginas.normalizar(pageable, Sort.by(Sort.Direction.DESC, "registradoEm")))
        .map(HistoricoCotacaoResponse::de);
  }

  @Transactional
  public void excluir(Long id) {
    Acao acao = obterEntidade(id);
    if (operacaoRepository.existsByAcaoId(id) || posicaoRepository.existsByAcaoId(id)) {
      throw ApiException.conflito(
          "ACAO_VINCULADA", "Não é possível excluir: existem operações ou posições com esta ação.");
    }
    repository.delete(acao);
  }

  @Transactional(readOnly = true)
  public Acao obterEntidade(Long id) {
    return repository
        .findById(id)
        .orElseThrow(
            () -> ApiException.naoEncontrado("ACAO_NAO_ENCONTRADA", "Ação não encontrada."));
  }

  private void registrarHistorico(Acao acao, Cotacao cotacao) {
    historicoRepository.save(
        new HistoricoCotacao(acao, cotacao.preco(), cotacao.fonte(), cotacao.dataHora()));
  }

  private TaxaCambio taxa(Moeda moeda) {
    return moeda == Moeda.USD ? cambioService.usdBrl() : null;
  }

  static String normalizarTicker(String ticker) {
    if (ticker == null || !ticker.trim().matches(AcaoDtos.REGEX_TICKER)) {
      throw ApiException.requisicaoInvalida("TICKER_INVALIDO", "Ticker inválido.");
    }
    return ticker.trim().toUpperCase(Locale.ROOT);
  }
}
