package br.com.vertice.carteira;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.vertice.carteira.integracao.BrapiClient;
import br.com.vertice.carteira.integracao.BrasilApiClient;
import br.com.vertice.carteira.integracao.CnpjWsClient;
import br.com.vertice.carteira.integracao.CvmDadosClient;
import br.com.vertice.carteira.integracao.PtaxClient;
import br.com.vertice.carteira.integracao.TwelveDataClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import feign.Request;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * Base dos testes de integração: contexto Spring completo, H2 em memória e as APIs externas
 * substituídas por dublês (nenhum teste depende de internet).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class IntegracaoBase {

  protected static final String ADMIN_EMAIL = "admin@teste.local";
  protected static final String ADMIN_SENHA = "Admin@Teste1";
  protected static final String SENHA_PADRAO = "Senha@Forte1";
  private static final AtomicInteger SEQUENCIA = new AtomicInteger();

  @Autowired protected MockMvc mvc;
  @Autowired protected ObjectMapper json;

  @MockitoBean protected BrapiClient brapi;
  @MockitoBean protected TwelveDataClient twelveData;
  @MockitoBean protected PtaxClient ptax;
  @MockitoBean protected BrasilApiClient brasilApi;
  @MockitoBean protected CnpjWsClient cnpjWs;
  @MockitoBean protected CvmDadosClient cvmDados;

  protected String tokenAdmin() throws Exception {
    return login(ADMIN_EMAIL, ADMIN_SENHA);
  }

  protected String login(String email, String senha) throws Exception {
    MvcResult r =
        mvc.perform(
                post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo(Map.of("email", email, "senha", senha))))
            .andExpect(status().isOk())
            .andReturn();
    return ler(r).get("token").asText();
  }

  /** Cadastra um investidor novo (e-mail único) e devolve o token dele. */
  protected Investidor novoInvestidor() throws Exception {
    String email = "investidor" + SEQUENCIA.incrementAndGet() + "@teste.local";
    MvcResult r =
        mvc.perform(
                post("/api/auth/cadastro")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        corpo(
                            Map.of(
                                "nome",
                                "Investidor Teste",
                                "email",
                                email,
                                "senha",
                                SENHA_PADRAO))))
            .andExpect(status().isCreated())
            .andReturn();
    long id = ler(r).get("id").asLong();
    return new Investidor(id, email, login(email, SENHA_PADRAO));
  }

  protected static String emailUnico(String prefixo) {
    return prefixo + SEQUENCIA.incrementAndGet() + "@teste.local";
  }

  protected String corpo(Object objeto) throws Exception {
    return json.writeValueAsString(objeto);
  }

  protected JsonNode ler(MvcResult r) throws Exception {
    return json.readTree(r.getResponse().getContentAsString(StandardCharsets.UTF_8));
  }

  protected static String bearer(String token) {
    return "Bearer " + token;
  }

  protected static FeignException.NotFound naoEncontrado() {
    return new FeignException.NotFound("404", requisicao(), null, Map.of());
  }

  protected static FeignException.ServiceUnavailable indisponivel() {
    return new FeignException.ServiceUnavailable("503", requisicao(), null, Map.of());
  }

  private static Request requisicao() {
    return Request.create(
        Request.HttpMethod.GET, "http://teste", Map.of(), null, StandardCharsets.UTF_8, null);
  }

  protected record Investidor(long id, String email, String token) {}
}
