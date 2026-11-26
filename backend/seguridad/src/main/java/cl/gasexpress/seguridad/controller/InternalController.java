package cl.gasexpress.seguridad.controller;

import cl.gasexpress.common.security.InternalKeys;
import cl.gasexpress.seguridad.service.AuthService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * InternalController (seguridad): endpoint solo para otros microservicios. Usuarios lo llama cuando cambia el
 * rol de una cuenta o la desactiva, para cerrar TODAS sus sesiones de inmediato. No está en el Gateway y exige X-Internal-Key.
 */
@Hidden
@RestController
@RequestMapping("/internal/sesiones")
public class InternalController {
  private final AuthService service;
  private final String key;

  public InternalController(AuthService s, @Value("${app.internal-key}") String k) {
    service = s;
    key = k;
  }

  @DeleteMapping("/{usuarioId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void revocar(
      @PathVariable Long usuarioId,
      @RequestHeader(value = "X-Internal-Key", defaultValue = "") String provided) {
    InternalKeys.exigir(key, provided);
    service.revocar(usuarioId);
  }
}
