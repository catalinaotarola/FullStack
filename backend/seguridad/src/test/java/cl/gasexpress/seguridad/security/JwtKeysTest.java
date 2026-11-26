package cl.gasexpress.seguridad.security;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** JwtKeysTest: comprueba que se generan las llaves RSA, que se reutilizan al reiniciar y que el JWKS público no incluye la privada. */
class JwtKeysTest {
  @Test
  void generaLlavesYLasReutiliza(@TempDir Path dir) throws Exception {
    JwtKeys a = new JwtKeys(dir.toString());
    assertTrue(Files.exists(dir.resolve("private.pk8")));
    JwtKeys b = new JwtKeys(dir.toString());
    assertEquals(a.publicJwks().toString(), b.publicJwks().toString(), "Al reiniciar se usan las mismas llaves");
  }

  @Test
  void jwksNoExponeLaLlavePrivada(@TempDir Path dir) throws Exception {
    String jwks = new JwtKeys(dir.toString()).publicJwks().toString();
    assertFalse(jwks.contains("\"d\""));
    assertTrue(jwks.contains("RSA"));
  }
}
