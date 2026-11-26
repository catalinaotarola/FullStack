package cl.gasexpress.usuarios.controller;

import cl.gasexpress.common.security.InternalKeys;
import cl.gasexpress.usuarios.dto.CredencialesRequest;
import cl.gasexpress.usuarios.dto.RegistroRequest;
import cl.gasexpress.usuarios.dto.UsuarioResponse;
import cl.gasexpress.usuarios.service.UsuariosService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * InternalController (usuarios): puertas SOLO para el microservicio Seguridad (/internal/usuarios/**).
 * No se publican en el Gateway y exigen X-Internal-Key. Sirven para verificar credenciales, leer una cuenta
 * por id y registrar clientes nuevos.
 */
@Hidden
@RestController
@RequestMapping("/internal/usuarios")
public class InternalController {
  private final UsuariosService service;
  private final String key;

  public InternalController(UsuariosService s, @Value("${app.internal-key}") String k) {
    service = s;
    key = k;
  }

  @PostMapping("/verificar")
  public UsuarioResponse verificar(
      @Valid @RequestBody CredencialesRequest c,
      @RequestHeader(value = "X-Internal-Key", defaultValue = "") String provided) {
    InternalKeys.exigir(key, provided);
    return service.verificar(c.usuario(), c.contrasena());
  }

  @GetMapping("/{id}")
  public UsuarioResponse obtener(
      @PathVariable Long id, @RequestHeader(value = "X-Internal-Key", defaultValue = "") String provided) {
    InternalKeys.exigir(key, provided);
    return service.obtener(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public UsuarioResponse registrar(
      @Valid @RequestBody RegistroRequest r,
      @RequestHeader(value = "X-Internal-Key", defaultValue = "") String provided) {
    InternalKeys.exigir(key, provided);
    return service.crear(r.nombre(), r.email(), r.contrasena(), "CLIENTE");
  }
}
