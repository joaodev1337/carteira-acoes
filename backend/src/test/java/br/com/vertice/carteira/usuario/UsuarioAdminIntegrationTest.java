package br.com.vertice.carteira.usuario;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.vertice.carteira.IntegracaoBase;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

@DisplayName("Usuários (admin): criar, listar, editar, papel, senha e proteções")
class UsuarioAdminIntegrationTest extends IntegracaoBase {

  private String admin;
  private long adminId;

  @BeforeEach
  void preparar() throws Exception {
    admin = tokenAdmin();
    adminId =
        ler(mvc.perform(get("/api/auth/me").header("Authorization", bearer(admin))).andReturn())
            .get("id")
            .asLong();
  }

  @Test
  void criaUsuarioAdministradorEListaComBusca() throws Exception {
    String email = emailUnico("gestor");
    mvc.perform(
            post("/api/usuarios")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    corpo(
                        Map.of(
                            "nome",
                            "Gestora Ana",
                            "email",
                            email,
                            "senha",
                            SENHA_PADRAO,
                            "papel",
                            "ADMIN"))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.papel").value("ADMIN"))
        .andExpect(jsonPath("$.senhaHash").doesNotExist());
    mvc.perform(
            get("/api/usuarios").param("busca", "gestora").header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].email").value(email));
  }

  @Test
  void criaUsuarioSemPapelComoInvestidor() throws Exception {
    mvc.perform(
            post("/api/usuarios")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    corpo(
                        Map.of(
                            "nome",
                            "Sem Papel",
                            "email",
                            emailUnico("sempapel"),
                            "senha",
                            SENHA_PADRAO))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.papel").value("USER"));
  }

  @Test
  void editaDadosDefineSenhaEAlteraPapel() throws Exception {
    Investidor inv = novoInvestidor();
    String novoEmail = emailUnico("renomeado");
    mvc.perform(
            put("/api/usuarios/" + inv.id())
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("nome", "Nome Novo", "email", novoEmail, "ativo", true))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nome").value("Nome Novo"))
        .andExpect(jsonPath("$.email").value(novoEmail));
    mvc.perform(
            put("/api/usuarios/" + inv.id() + "/senha")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("novaSenha", "Outra@Senha9"))))
        .andExpect(status().isOk());
    login(novoEmail, "Outra@Senha9");
    mvc.perform(
            put("/api/usuarios/" + inv.id() + "/papel")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("papel", "USER"))))
        .andExpect(status().isOk());
    mvc.perform(get("/api/usuarios/" + inv.id()).header("Authorization", bearer(admin)))
        .andExpect(jsonPath("$.papel").value("USER"));
  }

  @Test
  void emailDeOutroUsuarioDevolve409() throws Exception {
    Investidor a = novoInvestidor();
    Investidor b = novoInvestidor();
    mvc.perform(
            put("/api/usuarios/" + b.id())
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("nome", "B", "email", a.email(), "ativo", true))))
        .andExpect(status().isConflict());
    mvc.perform(
            post("/api/usuarios")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("nome", "C", "email", a.email(), "senha", SENHA_PADRAO))))
        .andExpect(status().isConflict());
  }

  @Test
  void adminNaoSeDesativaNemPerdeOProprioPapel() throws Exception {
    mvc.perform(
            put("/api/usuarios/" + adminId)
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("nome", "Admin", "email", ADMIN_EMAIL, "ativo", false))))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.codigo").value("OPERACAO_NAO_PERMITIDA"));
    mvc.perform(
            put("/api/usuarios/" + adminId + "/papel")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("papel", "USER"))))
        .andExpect(status().isUnprocessableEntity());
  }

  @Test
  void comDoisAdminsUmPodeRebaixarOOutro() throws Exception {
    Investidor inv = novoInvestidor();
    mvc.perform(
            put("/api/usuarios/" + inv.id() + "/papel")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("papel", "ADMIN"))))
        .andExpect(status().isOk());
    // agora há dois admins: o novo pode rebaixar o original
    mvc.perform(
            put("/api/usuarios/" + adminId + "/papel")
                .header("Authorization", bearer(inv.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("papel", "USER"))))
        .andExpect(status().isOk());
  }

  @Test
  void usuarioInexistenteDevolve404() throws Exception {
    mvc.perform(get("/api/usuarios/999999").header("Authorization", bearer(admin)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.codigo").value("USUARIO_NAO_ENCONTRADO"));
  }
}
