package br.com.vertice.carteira.observability;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.vertice.carteira.IntegracaoBase;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

@org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability
@DisplayName("Observabilidade (Módulo 13): health, métricas, correlação e documentação")
class ObservabilidadeIntegrationTest extends IntegracaoBase {

  @Test
  void healthComSondasDeLivenessEReadiness() throws Exception {
    mvc.perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"))
        .andExpect(jsonPath("$.groups[0]").value("liveness"));
    mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    mvc.perform(get("/actuator/info"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.app.autor").value("João Augusto"));
  }

  @Test
  void prometheusTrazMetricasDeNegocioEHttpComUriTemplate() throws Exception {
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("email", "x@teste.local", "senha", "Errada@1"))))
        .andExpect(status().isUnauthorized());
    String token = tokenAdmin();
    mvc.perform(get("/api/acoes/999").header("Authorization", bearer(token)))
        .andExpect(status().isNotFound());
    mvc.perform(get("/actuator/prometheus"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("carteira_login_tentativas_total")))
        .andExpect(content().string(containsString("uri=\"/api/acoes/{id}\"")))
        .andExpect(content().string(containsString("application=\"carteira-acoes\"")));
  }

  @Test
  void devolveOuGeraIdentificadorDeCorrelacao() throws Exception {
    mvc.perform(get("/actuator/health").header("X-Correlation-Id", "pedido-123456"))
        .andExpect(header().string("X-Correlation-Id", "pedido-123456"));
    // valor com quebra de linha (injeção em log) é descartado e substituído por um UUID
    mvc.perform(get("/actuator/health").header("X-Correlation-Id", "mal\nicioso"))
        .andExpect(header().string("X-Correlation-Id", matchesPattern("[0-9a-f-]{36}")));
  }

  @Test
  void documentacaoOpenApiPublica() throws Exception {
    mvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.info.title").value("Vértice Invest — API da Carteira de Ações"));
  }
}
