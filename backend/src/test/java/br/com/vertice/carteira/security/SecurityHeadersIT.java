package br.com.vertice.carteira.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.vertice.carteira.IntegracaoBase;
import org.junit.jupiter.api.Test;

/** Cabeçalhos exigidos pelos achados do OWASP ZAP (Módulo 11). */
class SecurityHeadersIT extends IntegracaoBase {

  @Test
  void respostasDaApiTrazemOsCabecalhosDeSeguranca() throws Exception {
    mvc.perform(get("/api/acoes").header("Authorization", bearer(tokenAdmin())))
        .andExpect(status().isOk())
        .andExpect(header().string("X-Content-Type-Options", "nosniff")) // ZAP 10021
        .andExpect(
            header()
                .string(
                    "Cache-Control", org.hamcrest.Matchers.containsString("no-store"))) // ZAP 10049
        .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin")) // ZAP 90004
        .andExpect(header().string("X-Frame-Options", "DENY"))
        .andExpect(header().string("Referrer-Policy", "no-referrer"));
  }

  @Test
  void mesmoErros401TrazemOsCabecalhos() throws Exception {
    mvc.perform(get("/api/carteiras"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().string("X-Content-Type-Options", "nosniff"))
        .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"));
  }
}
