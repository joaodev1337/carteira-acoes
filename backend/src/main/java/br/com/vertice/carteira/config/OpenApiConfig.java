package br.com.vertice.carteira.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  OpenAPI openApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Vértice Invest — API da Carteira de Ações")
                .version("1.0.0")
                .description(
                    "Carteiras, compra e venda de ações da B3 e dos EUA, cotações (Brapi, Twelve"
                        + " Data), câmbio PTAX e corretoras validadas na CVM.")
                .contact(new Contact().name("João Augusto")))
        // URL relativa: o Swagger funciona direto na 8085 e atrás do nginx (8088)
        .servers(List.of(new Server().url("/")))
        .components(
            new Components()
                .addSecuritySchemes(
                    "bearer",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
  }
}
