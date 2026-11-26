package cl.gasexpress.common.security;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/** SecuritySupportTest: verifica que el claim "roles" del JWT se convierte en ROLE_ADMIN / ROLE_CLIENTE (lo que usa hasRole). */
class SecuritySupportTest {
  @Test
  void convierteRolesDelTokenEnAutoridades() {
    Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").claim("roles", List.of("ADMIN")).claim("sub", "1")
        .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
    var auth = SecuritySupport.converter().convert(jwt);
    List<String> nombres = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    assertTrue(nombres.contains("ROLE_ADMIN"));
  }

  @Test
  void sinRolesNoHayAutoridades() {
    Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").claims(c -> c.putAll(Map.of("sub", "1")))
        .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
    assertTrue(SecuritySupport.converter().convert(jwt).getAuthorities().isEmpty());
  }
}
