package cl.gasexpress.usuarios.controller;

import cl.gasexpress.usuarios.dto.*;
import cl.gasexpress.usuarios.service.UsuariosService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/**
 * UsuariosController: API pública de administración de cuentas (/api/usuarios). SOLO rol ADMIN (lo exige
 * SecurityConfig). Solo recibe HTTP, valida el DTO con @Valid y delega todo a UsuariosService.
 */
@RestController
@RequestMapping("/api/usuarios")
public class UsuariosController {
  private final UsuariosService service;

  public UsuariosController(UsuariosService service) {
    this.service = service;
  }

  @GetMapping
  public List<UsuarioResponse> listar() {
    return service.listar();
  }
  @GetMapping("/desactivados")
  public List<UsuarioResponse> listarDesactivados() {
    return service.listarDesactivados();
}

  @GetMapping("/{id}")
  public UsuarioResponse obtener(@PathVariable Long id) {
    return service.obtener(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public UsuarioResponse crear(@Valid @RequestBody UsuarioCrearRequest r) {
    return service.crear(r.nombre(), r.email(), r.contrasena(), r.rol());
  }

  @PutMapping("/{id}")
  public UsuarioResponse editar(@PathVariable Long id, @Valid @RequestBody UsuarioUpdateRequest r) {
    return service.editar(id, r);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void eliminar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
    service.eliminar(id, jwt.getSubject());
  }
  @PutMapping("/{id}/reactivar")
  public UsuarioResponse reactivar(@PathVariable Long id) {
    return service.reactivar(id);
}
}
