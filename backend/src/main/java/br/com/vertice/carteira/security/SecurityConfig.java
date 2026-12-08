package br.com.vertice.carteira.security;

import br.com.vertice.carteira.common.ProblemaHttp;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Segurança da API: JWT sem sessão, regras por papel (USER/ADMIN) e respostas 401/403 em JSON. As
 * áreas administrativas também são protegidas com {@code @PreAuthorize} (defesa em profundidade).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

  private static final String ADMIN = "ADMIN";

  @Bean
  SecurityFilterChain filtroSeguranca(
      HttpSecurity http,
      UsuarioJwtConverter conversor,
      AuthenticationEntryPoint naoAutenticado,
      AccessDeniedHandler acessoNegado)
      throws Exception {
    http.csrf(
            AbstractHttpConfigurer::disable) // API stateless com Bearer token: sem cookie, sem CSRF
        .cors(cors -> {})
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .headers(
            h ->
                h.frameOptions(f -> f.deny())
                    .referrerPolicy(
                        r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                    .httpStrictTransportSecurity(
                        hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000)))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(HttpMethod.OPTIONS, "/**")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/cadastro")
                    .permitAll()
                    // Só health, info e prometheus estão expostos; o resto do /actuator responde
                    // 404.
                    // Em produção o Actuator deve ficar numa porta interna
                    // (management.server.port).
                    .requestMatchers("/actuator/**")
                    .permitAll()
                    .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**")
                    .permitAll()
                    .requestMatchers("/error")
                    .permitAll()
                    // ---- Área administrativa ----
                    .requestMatchers("/api/usuarios/**")
                    .hasRole(ADMIN)
                    .requestMatchers(HttpMethod.POST, "/api/acoes/**")
                    .hasRole(ADMIN)
                    .requestMatchers(HttpMethod.DELETE, "/api/acoes/**")
                    .hasRole(ADMIN)
                    .requestMatchers(HttpMethod.POST, "/api/corretoras/**")
                    .hasRole(ADMIN)
                    .requestMatchers(HttpMethod.DELETE, "/api/corretoras/**")
                    .hasRole(ADMIN)
                    .requestMatchers(
                        HttpMethod.GET, "/api/corretoras/cnpj/**", "/api/corretoras/cvm/**")
                    .hasRole(ADMIN)
                    .requestMatchers("/api/admin/**")
                    .hasRole(ADMIN)
                    // ---- Demais rotas: qualquer usuário autenticado ----
                    .requestMatchers("/api/**")
                    .authenticated()
                    .anyRequest()
                    .denyAll())
        .oauth2ResourceServer(
            oauth ->
                oauth
                    .jwt(jwt -> jwt.jwtAuthenticationConverter(conversor))
                    .authenticationEntryPoint(naoAutenticado)
                    .accessDeniedHandler(acessoNegado))
        .exceptionHandling(
            e -> e.authenticationEntryPoint(naoAutenticado).accessDeniedHandler(acessoNegado));
    return http.build();
  }

  @Bean
  AuthenticationEntryPoint naoAutenticado(ObjectMapper mapper) {
    return (request, response, ex) ->
        ProblemaHttp.escrever(
            response,
            mapper,
            HttpStatus.UNAUTHORIZED,
            "NAO_AUTENTICADO",
            "Autenticação necessária ou token inválido/expirado.");
  }

  @Bean
  AccessDeniedHandler acessoNegado(ObjectMapper mapper) {
    return (request, response, ex) ->
        ProblemaHttp.escrever(
            response,
            mapper,
            HttpStatus.FORBIDDEN,
            "ACESSO_NEGADO",
            "Você não tem permissão para acessar este recurso.");
  }

  @Bean
  SecretKey chaveJwt(JwtProperties propriedades) {
    byte[] bytes = propriedades.segredo().getBytes(StandardCharsets.UTF_8);
    return new SecretKeySpec(bytes, "HmacSHA256");
  }

  @Bean
  JwtEncoder jwtEncoder(SecretKey chave) {
    return new NimbusJwtEncoder(new ImmutableSecret<>(chave));
  }

  @Bean
  JwtDecoder jwtDecoder(SecretKey chave, JwtProperties propriedades) {
    NimbusJwtDecoder decoder =
        NimbusJwtDecoder.withSecretKey(chave).macAlgorithm(MacAlgorithm.HS256).build();
    decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(propriedades.emissor()));
    return decoder;
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource(
      @Value("${app.cors.origens-permitidas}") String origens) {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(
        Arrays.stream(origens.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Correlation-Id"));
    config.setExposedHeaders(List.of("X-Correlation-Id", "Retry-After"));
    config.setMaxAge(3600L);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", config);
    return source;
  }
}
