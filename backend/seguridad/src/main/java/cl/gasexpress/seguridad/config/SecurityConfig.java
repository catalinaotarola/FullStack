package cl.gasexpress.seguridad.config;

import cl.gasexpress.common.security.SecuritySupport;
import cl.gasexpress.seguridad.security.JwtKeys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * SecurityConfig (seguridad): define quién puede entrar a qué. Públicas: login, registro, refresh, logout, jwks,
 * docs y salud. /internal/** queda abierta a Spring Security porque la protege la X-Internal-Key (y el Gateway no
 * la publica). Todo lo demás (por ejemplo /api/auth/me) exige un JWT válido.
 */
@Configuration
public class SecurityConfig {
  @Bean
  JwtDecoder decoder(JwtKeys keys, @Value("${app.issuer}") String issuer) throws Exception {
    return keys.decoder(issuer);
  }

  @Bean
  SecurityFilterChain security(HttpSecurity h) throws Exception {
    SecuritySupport.base(h);
    h.authorizeHttpRequests(
        a ->
            a.requestMatchers(
                    "/api/auth/login",
                    "/api/auth/registro",
                    "/api/auth/refresh",
                    "/api/auth/logout",
                    "/api/auth/jwks",
                    "/internal/**",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/actuator/health")
                .permitAll()
                .anyRequest()
                .authenticated());
    return h.build();
  }
}
