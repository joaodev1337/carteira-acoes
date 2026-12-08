package br.com.vertice.carteira.carteira;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.vertice.carteira.IntegracaoBase;
import br.com.vertice.carteira.integracao.BrapiClient;
import br.com.vertice.carteira.integracao.BrasilApiClient;
import br.com.vertice.carteira.integracao.TwelveDataClient;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

@DisplayName("Carteiras e operações: compra, venda, preço médio, lucro e acesso")
class CarteiraOperacaoIntegrationTest extends IntegracaoBase {

  private String admin;
  private long corretoraId;
  private long petr4;
  private long aapl;
  private Investidor dono;

  @BeforeEach
  void preparar() throws Exception {
    admin = tokenAdmin();
    String cnpj = "02332886000104";
    given(brasilApi.corretoraCvm(cnpj))
        .willReturn(
            new BrasilApiClient.CorretoraCvm(
                cnpj,
                "XP",
                "XP",
                "EM FUNCIONAMENTO NORMAL",
                null,
                null,
                null,
                "RJ",
                "RIO",
                null,
                null,
                null,
                "3247"));
    given(brasilApi.cnpj(cnpj)).willThrow(indisponivel());
    given(cnpjWs.cnpj(cnpj)).willThrow(indisponivel());
    corretoraId = idDe(post("/api/corretoras"), Map.of("cnpj", cnpj), admin);

    given(brapi.cotacao(eq("PETR4"), any()))
        .willReturn(
            new BrapiClient.Resposta(
                List.of(
                    new BrapiClient.Resultado(
                        "PETR4",
                        "PETR4",
                        "Petrobras",
                        "BRL",
                        new BigDecimal("40.00"),
                        OffsetDateTime.now()))));
    petr4 = idDe(post("/api/acoes"), Map.of("ticker", "PETR4", "mercado", "BRASIL"), admin);
    given(twelveData.cotacao(eq("AAPL"), anyString()))
        .willReturn(
            new TwelveDataClient.Cotacao(
                "AAPL", "Apple Inc.", "USD", "100.00", null, null, null, null, null));
    aapl = idDe(post("/api/acoes"), Map.of("ticker", "AAPL", "mercado", "EUA"), admin);

    dono = novoInvestidor();
  }

  private long idDe(
      org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req,
      Object corpo,
      String token)
      throws Exception {
    return ler(mvc.perform(
                req.header("Authorization", bearer(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo(corpo)))
            .andExpect(status().isCreated())
            .andReturn())
        .get("id")
        .asLong();
  }

  private long novaCarteira(String token, String nome) throws Exception {
    return idDe(post("/api/carteiras"), Map.of("nome", nome, "corretoraId", corretoraId), token);
  }

  private Map<String, Object> ordem(
      long carteira, long acao, String qtd, String preco, String corretagem) {
    Map<String, Object> m = new HashMap<>();
    m.put("carteiraId", carteira);
    m.put("acaoId", acao);
    m.put("quantidade", new BigDecimal(qtd));
    if (preco != null) {
      m.put("precoUnitario", new BigDecimal(preco));
    }
    if (corretagem != null) {
      m.put("corretagem", new BigDecimal(corretagem));
    }
    return m;
  }

  @Test
  void fluxoCompletoComPrecoMedioELucro() throws Exception {
    long carteira = novaCarteira(dono.token(), "Dividendos");
    // 100 a R$ 30 + R$ 10 de corretagem = custo 3010
    idDe(
        post("/api/operacoes/compras"),
        ordem(carteira, petr4, "100", "30.00", "10.00"),
        dono.token());
    // 100 a R$ 34 + R$ 10 = custo 3410 → total 6420 / 200 = preço médio 32,10
    idDe(
        post("/api/operacoes/compras"),
        ordem(carteira, petr4, "100", "34.00", "10.00"),
        dono.token());
    // vende 50 a R$ 36 − R$ 10 = 1790; custo baixado 50 × 32,10 = 1605 → lucro realizado 185
    idDe(
        post("/api/operacoes/vendas"),
        ordem(carteira, petr4, "50", "36.00", "10.00"),
        dono.token());

    mvc.perform(
            get("/api/carteiras/" + carteira + "/acoes")
                .header("Authorization", bearer(dono.token())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].ticker").value("PETR4"))
        .andExpect(jsonPath("$.content[0].quantidade").value(150))
        .andExpect(jsonPath("$.content[0].precoMedio").value(32.1))
        .andExpect(jsonPath("$.content[0].lucroRealizado").value(185.0))
        // 150 × 40 (cotação atual) − 4815 (custo restante) = 1185
        .andExpect(jsonPath("$.content[0].lucroNaoRealizado").value(1185.0))
        .andExpect(jsonPath("$.content[0].precoMedioVenda").value(36.0));

    mvc.perform(
            get("/api/carteiras/" + carteira + "/resumo")
                .header("Authorization", bearer(dono.token())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.quantidadeAtivos").value(1))
        .andExpect(jsonPath("$.resumosPorMoeda[0].moeda").value("BRL"))
        .andExpect(jsonPath("$.resumosPorMoeda[0].valorAtual").value(6000.0))
        .andExpect(jsonPath("$.resumosPorMoeda[0].lucroTotal").value(1370.0))
        .andExpect(jsonPath("$.patrimonioTotalBrl").value(6000.0));

    mvc.perform(
            get("/api/operacoes/carteiras/" + carteira)
                .header("Authorization", bearer(dono.token())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].tipo").value("VENDA"))
        .andExpect(jsonPath("$.content[0].precoMedioCompra").value(32.1))
        .andExpect(jsonPath("$.content[0].resultadoVenda").value(185.0))
        .andExpect(jsonPath("$.page.totalElements").value(3));
  }

  @Test
  void carteiraComAcaoDosEuaConsolidaEmReais() throws Exception {
    long carteira = novaCarteira(dono.token(), "Exterior");
    idDe(post("/api/operacoes/compras"), ordem(carteira, aapl, "2", "90.00", null), dono.token());
    mvc.perform(
            get("/api/carteiras/" + carteira + "/resumo")
                .header("Authorization", bearer(dono.token())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.resumosPorMoeda[1].moeda").value("USD"))
        .andExpect(jsonPath("$.resumosPorMoeda[1].valorAtual").value(200.0))
        .andExpect(jsonPath("$.taxaUsdBrl").value(5.0))
        .andExpect(jsonPath("$.fonteTaxa").value("RESERVA"))
        .andExpect(jsonPath("$.patrimonioTotalBrl").value(1000.0));
  }

  @Test
  void compraSemPrecoUsaACotacaoAtual() throws Exception {
    long carteira = novaCarteira(dono.token(), "Mercado");
    mvc.perform(
            post("/api/operacoes/compras")
                .header("Authorization", bearer(dono.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(ordem(carteira, petr4, "10", null, null))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.precoUnitario").value(40.0))
        .andExpect(jsonPath("$.valorBruto").value(400.0))
        .andExpect(jsonPath("$.valorLiquido").value(400.0));
  }

  @Test
  void vendaMaiorQueAPosicaoDevolve422() throws Exception {
    long carteira = novaCarteira(dono.token(), "Curto");
    mvc.perform(
            post("/api/operacoes/vendas")
                .header("Authorization", bearer(dono.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(ordem(carteira, petr4, "1", "40", null))))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.codigo").value("QUANTIDADE_INSUFICIENTE"));
    idDe(post("/api/operacoes/compras"), ordem(carteira, petr4, "5", "40", null), dono.token());
    mvc.perform(
            post("/api/operacoes/vendas")
                .header("Authorization", bearer(dono.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(ordem(carteira, petr4, "6", "40", null))))
        .andExpect(status().isUnprocessableEntity());
  }

  @Test
  void quantidadeInvalidaDevolve400() throws Exception {
    long carteira = novaCarteira(dono.token(), "Validação");
    mvc.perform(
            post("/api/operacoes/compras")
                .header("Authorization", bearer(dono.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(ordem(carteira, petr4, "-5", "40", null))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos.quantidade").exists());
  }

  @Test
  void outroInvestidorNaoVeNemOperaACarteira() throws Exception {
    long carteira = novaCarteira(dono.token(), "Privada");
    String intruso = novoInvestidor().token();
    mvc.perform(get("/api/carteiras/" + carteira).header("Authorization", bearer(intruso)))
        .andExpect(status().isNotFound());
    mvc.perform(
            get("/api/carteiras/" + carteira + "/resumo").header("Authorization", bearer(intruso)))
        .andExpect(status().isNotFound());
    mvc.perform(
            post("/api/operacoes/compras")
                .header("Authorization", bearer(intruso))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(ordem(carteira, petr4, "1", "40", null))))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.codigo").value("CARTEIRA_NAO_ENCONTRADA"));
    mvc.perform(get("/api/carteiras").header("Authorization", bearer(intruso)))
        .andExpect(jsonPath("$.page.totalElements").value(0));
  }

  @Test
  void adminConsultaMasNaoOperaCarteiraDeInvestidor() throws Exception {
    long carteira = novaCarteira(dono.token(), "Auditada");
    long op =
        idDe(post("/api/operacoes/compras"), ordem(carteira, petr4, "1", "40", null), dono.token());
    mvc.perform(get("/api/carteiras/" + carteira).header("Authorization", bearer(admin)))
        .andExpect(status().isOk());
    mvc.perform(get("/api/operacoes/" + op).header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ticker").value("PETR4"));
    mvc.perform(
            get("/api/usuarios/" + dono.id() + "/carteiras").header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].nome").value("Auditada"));
    mvc.perform(
            post("/api/operacoes/vendas")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(ordem(carteira, petr4, "1", "40", null))))
        .andExpect(status().isNotFound());
  }

  @Test
  void renomeiaEExcluiCarteiraVazia() throws Exception {
    long carteira = novaCarteira(dono.token(), "Temporária");
    mvc.perform(
            put("/api/carteiras/" + carteira)
                .header("Authorization", bearer(dono.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("nome", "Renomeada"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nome").value("Renomeada"))
        .andExpect(jsonPath("$.corretoraNome").value("XP"));
    mvc.perform(delete("/api/carteiras/" + carteira).header("Authorization", bearer(dono.token())))
        .andExpect(status().isNoContent());
  }

  @Test
  void naoExcluiCarteiraComOperacoesNemCorretoraOuAcaoEmUso() throws Exception {
    long carteira = novaCarteira(dono.token(), "Com histórico");
    idDe(post("/api/operacoes/compras"), ordem(carteira, petr4, "1", "40", null), dono.token());
    mvc.perform(delete("/api/carteiras/" + carteira).header("Authorization", bearer(dono.token())))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.codigo").value("CARTEIRA_VINCULADA"));
    mvc.perform(delete("/api/corretoras/" + corretoraId).header("Authorization", bearer(admin)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.codigo").value("CORRETORA_VINCULADA"));
    mvc.perform(delete("/api/acoes/" + petr4).header("Authorization", bearer(admin)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.codigo").value("ACAO_VINCULADA"));
  }

  @Test
  void listaOperacoesDeTodasAsCarteirasComFiltroPorTipo() throws Exception {
    long c1 = novaCarteira(dono.token(), "A");
    long c2 = novaCarteira(dono.token(), "B");
    idDe(post("/api/operacoes/compras"), ordem(c1, petr4, "10", "40", null), dono.token());
    idDe(post("/api/operacoes/compras"), ordem(c2, aapl, "1", "100", null), dono.token());
    idDe(post("/api/operacoes/vendas"), ordem(c1, petr4, "5", "41", null), dono.token());
    mvc.perform(get("/api/operacoes").header("Authorization", bearer(dono.token())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(3));
    mvc.perform(
            get("/api/operacoes")
                .param("tipo", "VENDA")
                .header("Authorization", bearer(dono.token())))
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].carteiraNome").value("A"));
    mvc.perform(
            get("/api/carteiras").param("size", "1").header("Authorization", bearer(dono.token())))
        .andExpect(jsonPath("$.page.totalPages").value(2));
  }

  @Test
  void carteiraComCorretoraInexistenteDevolve404() throws Exception {
    mvc.perform(
            post("/api/carteiras")
                .header("Authorization", bearer(dono.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("nome", "X", "corretoraId", 999999))))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.codigo").value("CORRETORA_NAO_ENCONTRADA"));
    mvc.perform(get("/api/operacoes/999999").header("Authorization", bearer(dono.token())))
        .andExpect(status().isNotFound());
    mvc.perform(get("/api/carteiras/abc").header("Authorization", bearer(dono.token())))
        .andExpect(status().isBadRequest());
  }
}
