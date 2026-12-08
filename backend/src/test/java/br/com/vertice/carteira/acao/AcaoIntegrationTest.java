package br.com.vertice.carteira.acao;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.vertice.carteira.IntegracaoBase;
import br.com.vertice.carteira.integracao.BrapiClient;
import br.com.vertice.carteira.integracao.PtaxClient;
import br.com.vertice.carteira.integracao.TwelveDataClient;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

@DisplayName("Ações: cadastro pelo ticker, cotações (Brapi/Twelve Data), câmbio e histórico")
class AcaoIntegrationTest extends IntegracaoBase {

  private String admin;

  @BeforeEach
  void preparar() throws Exception {
    admin = tokenAdmin();
    given(ptax.cotacoesNoPeriodo(any()))
        .willReturn(
            new PtaxClient.Resposta(
                List.of(
                    new PtaxClient.Cotacao(
                        new BigDecimal("5.40"), new BigDecimal("5.41"), "2026-12-03 13:05:11.123"),
                    new PtaxClient.Cotacao(
                        new BigDecimal("5.69"),
                        new BigDecimal("5.70"),
                        "2026-12-04 13:09:23.81406"))));
  }

  private void brapiResponde(String ticker, String nome, String preco) {
    given(brapi.cotacao(eq(ticker), any()))
        .willReturn(
            new BrapiClient.Resposta(
                List.of(
                    new BrapiClient.Resultado(
                        ticker,
                        ticker,
                        nome,
                        "BRL",
                        new BigDecimal(preco),
                        OffsetDateTime.now()))));
  }

  private long criar(String ticker, String mercado) throws Exception {
    return ler(mvc.perform(
                post("/api/acoes")
                    .header("Authorization", bearer(admin))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo(Map.of("ticker", ticker, "mercado", mercado))))
            .andExpect(status().isCreated())
            .andReturn())
        .get("id")
        .asLong();
  }

  @Test
  void cadastraAcaoDaB3PelaBrapi() throws Exception {
    brapiResponde("ITSA4", "Itaúsa S.A.", "10.25");
    mvc.perform(
            post("/api/acoes")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("ticker", "itsa4", "mercado", "BRASIL"))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.ticker").value("ITSA4"))
        .andExpect(jsonPath("$.nomeEmpresa").value("Itaúsa S.A."))
        .andExpect(jsonPath("$.moeda").value("BRL"))
        .andExpect(jsonPath("$.cotacaoAtual").value(10.25))
        .andExpect(jsonPath("$.fonteCotacao").value("BRAPI"));
  }

  @Test
  void cadastraAcaoDosEuaPelaTwelveDataEConverteParaReal() throws Exception {
    given(twelveData.cotacao(eq("IBM"), anyString()))
        .willReturn(
            new TwelveDataClient.Cotacao(
                "IBM",
                "International Business Machines",
                "USD",
                "200.00",
                "2026-12-04",
                1796394600L,
                null,
                null,
                null));
    mvc.perform(
            post("/api/acoes")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("ticker", "IBM", "mercado", "EUA"))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.moeda").value("USD"))
        .andExpect(jsonPath("$.taxaUsdBrl").value(5.70))
        .andExpect(jsonPath("$.cotacaoEmBrl").value(1140.0))
        .andExpect(jsonPath("$.fonteCotacao").value("TWELVE_DATA"));
  }

  @Test
  void tickerDuplicadoDevolve409() throws Exception {
    brapiResponde("CSAN3", "Cosan", "8.00");
    criar("CSAN3", "BRASIL");
    mvc.perform(
            post("/api/acoes")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("ticker", "csan3", "mercado", "BRASIL"))))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.codigo").value("TICKER_DUPLICADO"));
  }

  @Test
  void tickerInexistenteNoProvedorDevolve404() throws Exception {
    given(brapi.cotacao(eq("XPTO3"), any())).willThrow(naoEncontrado());
    mvc.perform(
            post("/api/acoes")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("ticker", "XPTO3", "mercado", "BRASIL"))))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.codigo").value("TICKER_NAO_ENCONTRADO"));
  }

  @Test
  void twelveDataComSimboloInexistenteDevolve404() throws Exception {
    given(twelveData.cotacao(eq("NAOEX"), anyString()))
        .willReturn(
            new TwelveDataClient.Cotacao(
                null, null, null, null, null, null, 404, "error", "not found"));
    mvc.perform(
            get("/api/acoes/ticker/NAOEX")
                .param("mercado", "EUA")
                .header("Authorization", bearer(admin)))
        .andExpect(status().isNotFound());
  }

  @Test
  void provedorForaDoArUsaOSimuladorParaTickerConhecido() throws Exception {
    given(brapi.cotacao(eq("VALE3"), any())).willThrow(indisponivel());
    mvc.perform(
            post("/api/acoes")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("ticker", "VALE3", "mercado", "BRASIL"))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.fonteCotacao").value("SIMULADO"));
  }

  @Test
  void provedorForaDoArComTickerDesconhecidoDevolve502() throws Exception {
    given(twelveData.cotacao(eq("ABCD"), anyString()))
        .willReturn(
            new TwelveDataClient.Cotacao(null, null, null, null, null, null, 401, "error", "key"));
    mvc.perform(
            get("/api/acoes/ticker/ABCD")
                .param("mercado", "EUA")
                .header("Authorization", bearer(admin)))
        .andExpect(status().isBadGateway())
        .andExpect(jsonPath("$.codigo").value("COTACAO_INDISPONIVEL"));
  }

  @Test
  void tickerComCaracteresInvalidosDevolve400() throws Exception {
    mvc.perform(
            post("/api/acoes")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("ticker", "PETR4'; DROP TABLE", "mercado", "BRASIL"))))
        .andExpect(status().isBadRequest());
    mvc.perform(get("/api/acoes/ticker/%20").header("Authorization", bearer(admin)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void consultaPorTickerExigeMercadoQuandoNaoCadastrado() throws Exception {
    mvc.perform(get("/api/acoes/ticker/NOVO3").header("Authorization", bearer(admin)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.codigo").value("MERCADO_OBRIGATORIO"));
  }

  @Test
  void investidorListaEConsultaOCatalogo() throws Exception {
    brapiResponde("EGIE3", "Engie Brasil", "40.00");
    long id = criar("EGIE3", "BRASIL");
    String investidor = novoInvestidor().token();
    mvc.perform(
            get("/api/acoes")
                .param("busca", "engie")
                .param("mercado", "BRASIL")
                .header("Authorization", bearer(investidor)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].ticker").value("EGIE3"))
        .andExpect(jsonPath("$.page.totalElements").value(1));
    mvc.perform(get("/api/acoes/" + id).header("Authorization", bearer(investidor)))
        .andExpect(status().isOk());
    mvc.perform(get("/api/acoes/ticker/egie3").header("Authorization", bearer(investidor)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id));
    mvc.perform(get("/api/acoes/999999").header("Authorization", bearer(investidor)))
        .andExpect(status().isNotFound());
  }

  @Test
  void atualizaCotacaoEGuardaHistorico() throws Exception {
    brapiResponde("RADL3", "Raia Drogasil", "25.00");
    long id = criar("RADL3", "BRASIL");
    brapiResponde("RADL3", "Raia Drogasil", "26.50");
    mvc.perform(post("/api/acoes/" + id + "/cotacao").header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cotacaoAtual").value(26.5));
    mvc.perform(get("/api/acoes/" + id + "/historico").header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(2));
  }

  @Test
  void atualizaTodasAsCotacoesContandoFalhas() throws Exception {
    brapiResponde("TOTS3", "Totvs", "30.00");
    criar("TOTS3", "BRASIL");
    brapiResponde("LREN3", "Lojas Renner", "15.00");
    criar("LREN3", "BRASIL");
    given(brapi.cotacao(eq("LREN3"), any())).willThrow(naoEncontrado());
    mvc.perform(post("/api/acoes/atualizar-cotacoes").header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(2))
        .andExpect(jsonPath("$.atualizadas").value(1))
        .andExpect(jsonPath("$.falhas").value(1));
  }

  @Test
  void excluiAcaoSemOperacoes() throws Exception {
    brapiResponde("CMIG4", "Cemig", "11.00");
    long id = criar("CMIG4", "BRASIL");
    mvc.perform(delete("/api/acoes/" + id).header("Authorization", bearer(admin)))
        .andExpect(status().isNoContent());
    mvc.perform(get("/api/acoes/" + id).header("Authorization", bearer(admin)))
        .andExpect(status().isNotFound());
  }
}
