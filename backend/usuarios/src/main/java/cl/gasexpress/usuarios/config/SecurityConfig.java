package cl.gasexpress.usuarios.config;

import cl.gasexpress.common.security.SecuritySupport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * SecurityConfig (usuarios): este servicio NO emite tokens; solo los VALIDA con la llave pública que publica Seguridad
 * (JWKS). /api/usuarios/** exige rol ADMIN; /internal/** se protege con X-Internal-Key; el resto, denegado.
 * También declara el codificador BCrypt de contraseñas.
 */
@Configuration
public class SecurityConfig {
  @Bean
  BCryptPasswordEncoder passwords() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  JwtDecoder decoder(@Value("${app.jwks}") String jwks, @Value("${app.issuer}") String issuer) {
    return SecuritySupport.decoder(jwks, issuer);
  }

  @Bean
  SecurityFilterChain security(HttpSecurity h) throws Exception {
    SecuritySupport.base(h);
    h.authorizeHttpRequests(
        a ->
            a.requestMatchers(
                    "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/actuator/health", "/internal/**")
                .permitAll()
                .requestMatchers("/api/usuarios/**")
                .hasRole("ADMIN")
                .anyRequest()
                .denyAll());
    return h.build();
  }
}
