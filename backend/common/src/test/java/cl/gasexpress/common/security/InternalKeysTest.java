package cl.gasexpress.common.security;

import static org.junit.jupiter.api.Assertions.*;

import cl.gasexpress.common.exception.ApiException;
import org.junit.jupiter.api.Test;

/** InternalKeysTest: comprueba que la clave interna entre microservicios solo acepta la clave exacta (si no, 403). */
class InternalKeysTest {
  @Test
  void aceptaLaClaveCorrecta() {
    assertDoesNotThrow(() -> InternalKeys.exigir("secreta", "secreta"));
  }

  @Test
  void rechazaClaveIncorrecta() {
    assertEquals(403, assertThrows(ApiException.class, () -> InternalKeys.exigir("secreta", "otra")).status);
  }

  @Test
  void rechazaClaveNula() {
    assertEquals(403, assertThrows(ApiException.class, () -> InternalKeys.exigir("secreta", null)).status);
  }
}
