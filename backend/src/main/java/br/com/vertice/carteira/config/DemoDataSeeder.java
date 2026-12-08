package br.com.vertice.carteira.config;

import br.com.vertice.carteira.acao.Acao;
import br.com.vertice.carteira.acao.AcaoRepository;
import br.com.vertice.carteira.acao.HistoricoCotacao;
import br.com.vertice.carteira.acao.HistoricoCotacaoRepository;
import br.com.vertice.carteira.acao.Mercado;
import br.com.vertice.carteira.carteira.Carteira;
import br.com.vertice.carteira.carteira.CarteiraRepository;
import br.com.vertice.carteira.carteira.Posicao;
import br.com.vertice.carteira.carteira.PosicaoRepository;
import br.com.vertice.carteira.corretora.Corretora;
import br.com.vertice.carteira.corretora.CorretoraRepository;
import br.com.vertice.carteira.cotacao.Cotacao;
import br.com.vertice.carteira.operacao.Operacao;
import br.com.vertice.carteira.operacao.OperacaoRepository;
import br.com.vertice.carteira.operacao.TipoOperacao;
import br.com.vertice.carteira.usuario.Papel;
import br.com.vertice.carteira.usuario.Usuario;
import br.com.vertice.carteira.usuario.UsuarioRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dados de demonstração (somente com app.demo.habilitado=true, ligado no perfil dev): um
 * investidor, corretoras, catálogo de ações com 60 dias de histórico e duas carteiras com
 * operações. Não chama APIs externas, para a aplicação subir rápido e sem internet.
 */
@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.demo.habilitado", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

  static final String EMAIL_INVESTIDOR = "investidor@vertice.local";
  static final String SENHA_INVESTIDOR = "Investidor@2026";

  private final UsuarioRepository usuarios;
  private final CorretoraRepository corretoras;
  private final AcaoRepository acoes;
  private final HistoricoCotacaoRepository historico;
  private final CarteiraRepository carteiras;
  private final PosicaoRepository posicoes;
  private final OperacaoRepository operacoes;
  private final PasswordEncoder encoder;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (acoes.count() > 0) {
      return;
    }
    Usuario investidor =
        usuarios
            .findByEmailIgnoreCase(EMAIL_INVESTIDOR)
            .orElseGet(
                () ->
                    usuarios.save(
                        new Usuario(
                            "Investidor Demonstração",
                            EMAIL_INVESTIDOR,
                            encoder.encode(SENHA_INVESTIDOR),
                            Papel.USER)));

    Corretora xp =
        corretora(
            "02332886000104",
            "XP INVESTIMENTOS CCTVM S.A.",
            "XP Investimentos",
            "3247",
            "RJ",
            "RIO DE JANEIRO");
    Corretora btg =
        corretora(
            "43815158000122", "BTG PACTUAL CTVM S.A.", "BTG Pactual", "3212", "SP", "SAO PAULO");
    corretora(
        "62169875000179",
        "NU INVEST CORRETORA DE VALORES S.A.",
        "Nu Invest",
        "1529",
        "SP",
        "SAO PAULO");

    Map<String, Acao> catalogo = new HashMap<>();
    Object[][] dados = {
      {"PETR4", "Petróleo Brasileiro S.A. — Petrobras", Mercado.BRASIL, "38.50"},
      {"VALE3", "Vale S.A.", Mercado.BRASIL, "61.20"},
      {"ITUB4", "Itaú Unibanco Holding S.A.", Mercado.BRASIL, "35.80"},
      {"WEGE3", "WEG S.A.", Mercado.BRASIL, "52.30"},
      {"BBAS3", "Banco do Brasil S.A.", Mercado.BRASIL, "27.90"},
      {"AAPL", "Apple Inc.", Mercado.EUA, "228.40"},
      {"MSFT", "Microsoft Corporation", Mercado.EUA, "415.20"},
      {"NVDA", "NVIDIA Corporation", Mercado.EUA, "121.70"}
    };
    int semente = 0; // oscilação determinística, sem gerador aleatório
    OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
    for (Object[] d : dados) {
      Acao acao = acoes.save(new Acao((String) d[0], (String) d[1], (Mercado) d[2]));
      BigDecimal preco = new BigDecimal((String) d[3]).multiply(new BigDecimal("0.88"));
      semente++;
      for (int dia = 60; dia >= 0; dia--) {
        double passo = 1.002 + 0.012 * Math.sin(dia * 0.7 + semente * 1.3);
        preco = preco.multiply(BigDecimal.valueOf(passo)).setScale(2, RoundingMode.HALF_UP);
        historico.save(new HistoricoCotacao(acao, preco, "CARGA_INICIAL", agora.minusDays(dia)));
      }
      acao.aplicarCotacao(new Cotacao(acao.getTicker(), null, preco, agora, "CARGA_INICIAL"));
      catalogo.put(acao.getTicker(), acao);
    }

    Carteira longoPrazo = carteiras.save(new Carteira("Longo Prazo", investidor, xp));
    operar(
        longoPrazo, catalogo.get("PETR4"), TipoOperacao.COMPRA, "200", "34.10", "4.90", 50, agora);
    operar(
        longoPrazo, catalogo.get("VALE3"), TipoOperacao.COMPRA, "100", "58.40", "4.90", 45, agora);
    operar(
        longoPrazo, catalogo.get("ITUB4"), TipoOperacao.COMPRA, "150", "32.70", "4.90", 40, agora);
    operar(longoPrazo, catalogo.get("PETR4"), TipoOperacao.VENDA, "50", "37.20", "4.90", 20, agora);
    operar(
        longoPrazo, catalogo.get("WEGE3"), TipoOperacao.COMPRA, "80", "49.90", "4.90", 12, agora);

    Carteira exterior = carteiras.save(new Carteira("Exterior (EUA)", investidor, btg));
    operar(exterior, catalogo.get("AAPL"), TipoOperacao.COMPRA, "10", "205.30", "1.00", 35, agora);
    operar(exterior, catalogo.get("MSFT"), TipoOperacao.COMPRA, "5", "398.10", "1.00", 30, agora);
    operar(exterior, catalogo.get("NVDA"), TipoOperacao.COMPRA, "20", "110.40", "1.00", 15, agora);

    log.atInfo().setMessage("dados_demonstracao_carregados").log();
  }

  private Corretora corretora(
      String cnpj, String razao, String fantasia, String codigoCvm, String uf, String cidade) {
    Corretora c = new Corretora(cnpj, razao);
    c.setNomeFantasia(fantasia);
    c.setCodigoCvm(codigoCvm);
    c.setSituacaoCvm("EM FUNCIONAMENTO NORMAL");
    c.setSituacaoCadastral("ATIVA");
    c.setUf(uf);
    c.setCidade(cidade);
    c.setValidadaCvmEm(OffsetDateTime.now(ZoneOffset.UTC));
    return corretoras.save(c);
  }

  private void operar(
      Carteira carteira,
      Acao acao,
      TipoOperacao tipo,
      String quantidade,
      String preco,
      String corretagem,
      int diasAtras,
      OffsetDateTime agora) {
    BigDecimal qtd = new BigDecimal(quantidade);
    Posicao posicao =
        posicoes
            .findByCarteiraIdAndAcaoId(carteira.getId(), acao.getId())
            .orElseGet(() -> new Posicao(carteira, acao));
    if (tipo == TipoOperacao.COMPRA) {
      posicao.adicionar(qtd);
    } else {
      posicao.remover(qtd);
    }
    posicoes.save(posicao);
    operacoes.save(
        Operacao.builder()
            .carteira(carteira)
            .acao(acao)
            .tipo(tipo)
            .quantidade(qtd)
            .precoUnitario(new BigDecimal(preco))
            .corretagem(new BigDecimal(corretagem))
            .executadaEm(agora.minusDays(diasAtras))
            .build());
  }
}
