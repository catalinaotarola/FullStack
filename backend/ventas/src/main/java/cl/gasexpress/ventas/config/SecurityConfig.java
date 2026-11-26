package cl.gasexpress.ventas.config;

import cl.gasexpress.common.security.SecuritySupport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * SecurityConfig (ventas): valida JWT con la llave pública de Seguridad. Cambiar el estado de una venta exige rol ADMIN;
 * el resto de /api/ventas exige estar autenticado como ADMIN o CLIENTE. Todo lo demás, denegado.
 */
@Configuration
public class SecurityConfig {
  @Bean
  JwtDecoder decoder(@Value("${app.jwks}") String jwks, @Value("${app.issuer}") String issuer) {
    return SecuritySupport.decoder(jwks, issuer);
  }

  @Bean
  SecurityFilterChain security(HttpSecurity h) throws Exception {
    SecuritySupport.base(h);
    h.authorizeHttpRequests(
        a ->
            a.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/actuator/health")
                .permitAll()
                .requestMatchers(HttpMethod.PUT, "/api/ventas/*/estado")
                .hasRole("ADMIN")
                .requestMatchers("/api/ventas/**")
                .hasAnyRole("ADMIN", "CLIENTE")
                .anyRequest()
                .denyAll());
    return h.build();
  }
}
