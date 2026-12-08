package br.com.vertice.carteira.carteira;

import br.com.vertice.carteira.acao.Acao;
import br.com.vertice.carteira.acao.AcaoDtos.Conversao;
import br.com.vertice.carteira.acao.Moeda;
import br.com.vertice.carteira.carteira.CarteiraDtos.AtualizarCarteiraRequest;
import br.com.vertice.carteira.carteira.CarteiraDtos.CarteiraRequest;
import br.com.vertice.carteira.carteira.CarteiraDtos.CarteiraResponse;
import br.com.vertice.carteira.carteira.CarteiraDtos.CarteiraResumoResponse;
import br.com.vertice.carteira.carteira.CarteiraDtos.PosicaoResponse;
import br.com.vertice.carteira.carteira.CarteiraDtos.ResumoMoeda;
import br.com.vertice.carteira.common.ApiException;
import br.com.vertice.carteira.common.Paginas;
import br.com.vertice.carteira.corretora.Corretora;
import br.com.vertice.carteira.corretora.CorretoraService;
import br.com.vertice.carteira.cotacao.CambioService;
import br.com.vertice.carteira.cotacao.CambioService.TaxaCambio;
import br.com.vertice.carteira.operacao.Operacao;
import br.com.vertice.carteira.operacao.OperacaoRepository;
import br.com.vertice.carteira.security.UsuarioAtual;
import br.com.vertice.carteira.usuario.Usuario;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carteiras do investidor. Regras de acesso: só o dono altera e opera; o administrador pode
 * consultar (somente leitura). Carteira de outra pessoa responde 404 para não revelar que existe.
 */
@Service
@RequiredArgsConstructor
public class CarteiraService {

  private final CarteiraRepository repository;
  private final OperacaoRepository operacaoRepository;
  private final PosicaoRepository posicaoRepository;
  private final CorretoraService corretoraService;
  private final CambioService cambioService;
  private final UsuarioAtual usuarioAtual;

  @Transactional
  public CarteiraResponse criar(CarteiraRequest request) {
    Usuario dono = usuarioAtual.obter();
    Corretora corretora = corretoraService.obterEntidade(request.corretoraId());
    Carteira carteira = repository.save(new Carteira(request.nome().trim(), dono, corretora));
    return CarteiraResponse.de(carteira);
  }

  @Transactional(readOnly = true)
  public Page<CarteiraResponse> listarMinhas(Pageable pageable) {
    return repository
        .findByUsuarioId(usuarioAtual.id(), Paginas.normalizar(pageable, Sort.by("nome")))
        .map(CarteiraResponse::de);
  }

  @Transactional(readOnly = true)
  public Page<CarteiraResponse> listarDoUsuario(Long usuarioId, Pageable pageable) {
    return repository
        .findByUsuarioId(usuarioId, Paginas.normalizar(pageable, Sort.by("nome")))
        .map(CarteiraResponse::de);
  }

  @Transactional(readOnly = true)
  public CarteiraResponse buscar(Long id) {
    return CarteiraResponse.de(obterParaLeitura(id));
  }

  @Transactional
  public CarteiraResponse atualizar(Long id, AtualizarCarteiraRequest request) {
    Carteira carteira = obterDoDono(id);
    carteira.setNome(request.nome().trim());
    return CarteiraResponse.de(carteira);
  }

  @Transactional
  public void excluir(Long id) {
    Carteira carteira = obterDoDono(id);
    if (operacaoRepository.existsByCarteiraId(id) || posicaoRepository.existsByCarteiraId(id)) {
      throw ApiException.conflito(
          "CARTEIRA_VINCULADA",
          "Não é possível excluir: a carteira já possui operações registradas.");
    }
    repository.delete(carteira);
  }

  @Transactional(readOnly = true)
  public Page<PosicaoResponse> posicoes(Long id, Pageable pageable) {
    Carteira carteira = obterParaLeitura(id);
    List<PosicaoResponse> todas = calcularPosicoes(carteira, cambioService.usdBrl());
    Pageable p = Paginas.normalizar(pageable, Sort.unsorted());
    int inicio = (int) Math.min(p.getOffset(), todas.size());
    int fim = Math.min(inicio + p.getPageSize(), todas.size());
    return new PageImpl<>(todas.subList(inicio, fim), p, todas.size());
  }

  @Transactional(readOnly = true)
  public CarteiraResumoResponse resumo(Long id) {
    Carteira carteira = obterParaLeitura(id);
    TaxaCambio taxa = cambioService.usdBrl();
    List<PosicaoResponse> posicoes = calcularPosicoes(carteira, taxa);
    Map<Moeda, List<PosicaoResponse>> porMoeda = new LinkedHashMap<>();
    for (Moeda m : Moeda.values()) {
      porMoeda.put(m, new ArrayList<>());
    }
    posicoes.forEach(p -> porMoeda.get(p.moeda()).add(p));

    List<ResumoMoeda> resumos = new ArrayList<>();
    BigDecimal patrimonioBrl = BigDecimal.ZERO;
    BigDecimal lucroBrl = BigDecimal.ZERO;
    for (Map.Entry<Moeda, List<PosicaoResponse>> e : porMoeda.entrySet()) {
      ResumoMoeda r = somar(e.getKey(), e.getValue());
      resumos.add(r);
      BigDecimal fator = e.getKey() == Moeda.USD ? taxa.valor() : BigDecimal.ONE;
      patrimonioBrl = patrimonioBrl.add(r.valorAtual().multiply(fator));
      lucroBrl = lucroBrl.add(r.lucroTotal().multiply(fator));
    }
    int ativos = (int) posicoes.stream().filter(p -> p.quantidade().signum() > 0).count();
    return new CarteiraResumoResponse(
        carteira.getId(),
        carteira.getNome(),
        CarteiraResponse.de(carteira).corretoraNome(),
        ativos,
        resumos,
        patrimonioBrl.setScale(2, RoundingMode.HALF_UP),
        lucroBrl.setScale(2, RoundingMode.HALF_UP),
        taxa.valor(),
        taxa.fonte());
  }

  /** Posições com quantidade em carteira (ou com resultado realizado), ordenadas por ticker. */
  List<PosicaoResponse> calcularPosicoes(Carteira carteira, TaxaCambio taxa) {
    Map<Long, List<Operacao>> porAcao = new LinkedHashMap<>();
    Map<Long, Acao> acoes = new LinkedHashMap<>();
    for (Operacao op : operacaoRepository.cronologiaDaCarteira(carteira.getId())) {
      porAcao.computeIfAbsent(op.getAcao().getId(), k -> new ArrayList<>()).add(op);
      acoes.putIfAbsent(op.getAcao().getId(), op.getAcao());
    }
    List<PosicaoResponse> resultado = new ArrayList<>();
    porAcao.forEach(
        (acaoId, ops) -> {
          Acao acao = acoes.get(acaoId);
          CalculadoraPosicao.Resultado r = CalculadoraPosicao.calcular(ops, acao.getCotacaoAtual());
          Conversao conv = Conversao.de(acao.getMoeda(), r.valorAtual(), taxa);
          resultado.add(
              new PosicaoResponse(
                  carteira.getId(),
                  acaoId,
                  acao.getTicker(),
                  acao.getNomeEmpresa(),
                  acao.getMercado(),
                  acao.getMoeda(),
                  r.quantidade(),
                  acao.getCotacaoAtual(),
                  acao.getCotacaoEm(),
                  r.precoMedio(),
                  r.valorInvestidoAtual(),
                  r.valorAtual(),
                  conv.valorBrl(),
                  conv.taxa(),
                  r.valorTotalComprado(),
                  r.valorTotalVendido(),
                  r.precoMedioVenda(),
                  r.lucroRealizado(),
                  r.lucroNaoRealizado(),
                  r.lucroTotal(),
                  rentabilidade(r)));
        });
    resultado.sort(
        Comparator.comparing((PosicaoResponse p) -> p.quantidade().signum() == 0)
            .thenComparing(PosicaoResponse::ticker));
    return resultado;
  }

  private static BigDecimal rentabilidade(CalculadoraPosicao.Resultado r) {
    if (r.lucroNaoRealizado() == null || r.valorInvestidoAtual().signum() == 0) {
      return null;
    }
    return r.lucroNaoRealizado()
        .multiply(BigDecimal.valueOf(100))
        .divide(r.valorInvestidoAtual(), 2, RoundingMode.HALF_UP);
  }

  private static ResumoMoeda somar(Moeda moeda, List<PosicaoResponse> posicoes) {
    BigDecimal valorAtual = BigDecimal.ZERO;
    BigDecimal investido = BigDecimal.ZERO;
    BigDecimal comprado = BigDecimal.ZERO;
    BigDecimal vendido = BigDecimal.ZERO;
    BigDecimal realizado = BigDecimal.ZERO;
    BigDecimal naoRealizado = BigDecimal.ZERO;
    for (PosicaoResponse p : posicoes) {
      valorAtual = valorAtual.add(nz(p.valorAtual()));
      investido = investido.add(p.valorInvestidoAtual());
      comprado = comprado.add(p.valorTotalComprado());
      vendido = vendido.add(p.valorTotalVendido());
      realizado = realizado.add(p.lucroRealizado());
      naoRealizado = naoRealizado.add(nz(p.lucroNaoRealizado()));
    }
    return new ResumoMoeda(
        moeda,
        escala(valorAtual),
        escala(investido),
        escala(comprado),
        escala(vendido),
        escala(realizado),
        escala(naoRealizado),
        escala(realizado.add(naoRealizado)));
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  private static BigDecimal escala(BigDecimal v) {
    return v.setScale(2, RoundingMode.HALF_UP);
  }

  /** Dono ou administrador (somente leitura). */
  @Transactional(readOnly = true)
  public Carteira obterParaLeitura(Long id) {
    Carteira carteira = carregar(id);
    if (carteira.pertenceA(usuarioAtual.id()) || usuarioAtual.obter().isAdmin()) {
      return carteira;
    }
    throw naoEncontrada();
  }

  /** Somente o dono. */
  @Transactional(readOnly = true)
  public Carteira obterDoDono(Long id) {
    Carteira carteira = carregar(id);
    if (!carteira.pertenceA(usuarioAtual.id())) {
      throw naoEncontrada();
    }
    return carteira;
  }

  private Carteira carregar(Long id) {
    return repository.findWithDetalhesById(id).orElseThrow(CarteiraService::naoEncontrada);
  }

  private static ApiException naoEncontrada() {
    return ApiException.naoEncontrado("CARTEIRA_NAO_ENCONTRADA", "Carteira não encontrada.");
  }
}
