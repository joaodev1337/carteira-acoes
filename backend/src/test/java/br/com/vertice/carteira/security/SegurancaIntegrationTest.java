package br.com.vertice.carteira.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.vertice.carteira.IntegracaoBase;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * O que o professor confere: área ADMIN inacessível ao investidor, mesmo conhecendo a URL, e token
 * adulterado sem efeito.
 */
@DisplayName("Segurança: autenticação e autorização por papel (USER × ADMIN)")
class SegurancaIntegrationTest extends IntegracaoBase {

  @Test
  void semTokenDevolve401EmJson() throws Exception {
    mvc.perform(get("/api/carteiras"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
  }

  @Test
  void tokenInvalidoDevolve401() throws Exception {
    mvc.perform(get("/api/carteiras").header("Authorization", "Bearer abc.def.ghi"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void tokenAdulteradoParaAdminEhRecusado() throws Exception {
    Investidor inv = novoInvestidor();
    String[] partes = inv.token().split("\\.");
    String payload = new String(Base64.getUrlDecoder().decode(partes[1]));
    String adulterado =
        Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(payload.replace("\"USER\"", "\"ADMIN\"").getBytes());
    String tokenFalso = partes[0] + "." + adulterado + "." + partes[2];
    mvc.perform(get("/api/usuarios").header("Authorization", bearer(tokenFalso)))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void investidorNaoAcessaNenhumaRotaAdministrativa() throws Exception {
    String token = novoInvestidor().token();
    mvc.perform(get("/api/usuarios").header("Authorization", bearer(token)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
    mvc.perform(get("/api/admin/painel").header("Authorization", bearer(token)))
        .andExpect(status().isForbidden());
    mvc.perform(get("/api/corretoras/cvm").header("Authorization", bearer(token)))
        .andExpect(status().isForbidden());
    mvc.perform(
            post("/api/acoes")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("ticker", "PETR4", "mercado", "BRASIL"))))
        .andExpect(status().isForbidden());
    mvc.perform(
            post("/api/corretoras")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("cnpj", "02332886000104"))))
        .andExpect(status().isForbidden());
  }

  @Test
  void adminAcessaOPainel() throws Exception {
    mvc.perform(get("/api/admin/painel").header("Authorization", bearer(tokenAdmin())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.administradoresAtivos").value(1));
  }

  @Test
  void usuarioDesativadoPerdeOAcessoNaHora() throws Exception {
    Investidor inv = novoInvestidor();
    mvc.perform(
            put("/api/usuarios/" + inv.id())
                .header("Authorization", bearer(tokenAdmin()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("nome", "Investidor", "email", inv.email(), "ativo", false))))
        .andExpect(status().isOk());
    mvc.perform(get("/api/carteiras").header("Authorization", bearer(inv.token())))
        .andExpect(status().isUnauthorized());
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("email", inv.email(), "senha", SENHA_PADRAO))))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.codigo").value("USUARIO_INATIVO"));
  }

  @Test
  void papelVemDoBancoEPromocaoValeImediatamente() throws Exception {
    Investidor inv = novoInvestidor();
    mvc.perform(get("/api/usuarios").header("Authorization", bearer(inv.token())))
        .andExpect(status().isForbidden());
    mvc.perform(
            put("/api/usuarios/" + inv.id() + "/papel")
                .header("Authorization", bearer(tokenAdmin()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("papel", "ADMIN"))))
        .andExpect(status().isOk());
    mvc.perform(get("/api/usuarios").header("Authorization", bearer(inv.token())))
        .andExpect(status().isOk());
  }

  @Test
  void actuatorExpoeSoOMinimo() throws Exception {
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    mvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
    mvc.perform(get("/actuator/beans")).andExpect(status().isNotFound());
    mvc.perform(get("/actuator/heapdump")).andExpect(status().isNotFound());
  }

  @Test
  void rotaForaDaApiEhNegada() throws Exception {
    mvc.perform(get("/qualquer-coisa")).andExpect(status().isUnauthorized());
  }

  @Test
  void metodoNaoSuportadoDevolve405() throws Exception {
    mvc.perform(put("/api/auth/me").header("Authorization", bearer(tokenAdmin())))
        .andExpect(status().isMethodNotAllowed());
  }
}
