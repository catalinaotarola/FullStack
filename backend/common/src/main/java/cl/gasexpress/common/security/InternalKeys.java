package cl.gasexpress.common.security;

import cl.gasexpress.common.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * InternalKeys: verifica la cabecera "X-Internal-Key" que usan los microservicios para hablarse
 * entre sí (llamadas /internal/**). Esas rutas NO existen en el Gateway, así que el navegador no
 * puede llegar a ellas; además exigen esta clave compartida. La comparación es de tiempo constante.
 */
public final class InternalKeys {
  private InternalKeys() {}

  public static void exigir(String esperada, String recibida) {
    byte[] a = esperada.getBytes(StandardCharsets.UTF_8);
    byte[] b = (recibida == null ? "" : recibida).getBytes(StandardCharsets.UTF_8);
    if (!MessageDigest.isEqual(a, b)) throw new ApiException(403, "Servicio no autorizado.");
  }
}
