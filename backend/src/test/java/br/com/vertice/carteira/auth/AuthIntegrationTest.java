package br.com.vertice.carteira.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.vertice.carteira.IntegracaoBase;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

@DisplayName("Autenticação: login, cadastro, senha e força bruta")
class AuthIntegrationTest extends IntegracaoBase {

  @Test
  void loginDoAdminDevolveTokenEPapel() throws Exception {
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("email", ADMIN_EMAIL, "senha", ADMIN_SENHA))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token", notNullValue()))
        .andExpect(jsonPath("$.tipo").value("Bearer"))
        .andExpect(jsonPath("$.papel").value("ADMIN"));
  }

  @Test
  void senhaErradaDevolve401ComMensagemGenerica() throws Exception {
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("email", ADMIN_EMAIL, "senha", "Errada@123"))))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.codigo").value("CREDENCIAIS_INVALIDAS"));
  }

  @Test
  void emailInexistenteTemAMesmaRespostaDeSenhaErrada() throws Exception {
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("email", "ninguem@teste.local", "senha", "Errada@123"))))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos."));
  }

  @Test
  void bloqueiaForcaBrutaDepoisDeCincoFalhas() throws Exception {
    Investidor inv = novoInvestidor();
    for (int i = 0; i < 5; i++) {
      mvc.perform(
              post("/api/auth/login")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(corpo(Map.of("email", inv.email(), "senha", "Errada@123"))))
          .andExpect(status().isUnauthorized());
    }
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("email", inv.email(), "senha", SENHA_PADRAO))))
        .andExpect(status().isTooManyRequests())
        .andExpect(jsonPath("$.codigo").value("MUITAS_TENTATIVAS"));
  }

  @Test
  void cadastroPublicoSempreCriaInvestidor() throws Exception {
    mvc.perform(
            post("/api/auth/cadastro")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    corpo(
                        Map.of(
                            "nome", "Maria", "email", emailUnico("maria"), "senha", SENHA_PADRAO))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.papel").value("USER"))
        .andExpect(jsonPath("$.ativo").value(true));
  }

  @Test
  void cadastroRecusaCampoExtraParaNaoVirarAdmin() throws Exception {
    mvc.perform(
            post("/api/auth/cadastro")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    corpo(
                        Map.of(
                            "nome",
                            "Hacker",
                            "email",
                            emailUnico("hacker"),
                            "senha",
                            SENHA_PADRAO,
                            "papel",
                            "ADMIN"))))
        .andExpect(status().isBadRequest());
  }

  @Test
  void cadastroRecusaSenhaFraca() throws Exception {
    mvc.perform(
            post("/api/auth/cadastro")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    corpo(
                        Map.of("nome", "Fraca", "email", emailUnico("fraca"), "senha", "123456"))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
        .andExpect(jsonPath("$.campos.senha", containsString("maiúscula")));
  }

  @Test
  void cadastroRecusaEmailDuplicado() throws Exception {
    Investidor inv = novoInvestidor();
    mvc.perform(
            post("/api/auth/cadastro")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    corpo(
                        Map.of(
                            "nome",
                            "Outro",
                            "email",
                            inv.email().toUpperCase(),
                            "senha",
                            SENHA_PADRAO))))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.codigo").value("EMAIL_DUPLICADO"));
  }

  @Test
  void meDevolveOsDadosDoUsuarioDoToken() throws Exception {
    Investidor inv = novoInvestidor();
    mvc.perform(get("/api/auth/me").header("Authorization", bearer(inv.token())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(inv.email()))
        .andExpect(jsonPath("$.papel").value("USER"));
  }

  @Test
  void alteraAPropriaSenhaConferindoASenhaAtual() throws Exception {
    Investidor inv = novoInvestidor();
    mvc.perform(
            put("/api/auth/senha")
                .header("Authorization", bearer(inv.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("senhaAtual", "Errada@123", "novaSenha", "Nova@Senha2"))))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.codigo").value("SENHA_ATUAL_INCORRETA"));

    mvc.perform(
            put("/api/auth/senha")
                .header("Authorization", bearer(inv.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("senhaAtual", SENHA_PADRAO, "novaSenha", "Nova@Senha2"))))
        .andExpect(status().isNoContent());

    login(inv.email(), "Nova@Senha2");
  }

  @Test
  void corpoMalformadoDevolve400() throws Exception {
    mvc.perform(
            post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{nao-e-json"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.codigo").value("REQUISICAO_MALFORMADA"));
  }
}
