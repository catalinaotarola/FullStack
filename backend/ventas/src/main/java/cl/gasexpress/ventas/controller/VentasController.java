package cl.gasexpress.ventas.controller;

import cl.gasexpress.ventas.dto.EstadoRequest;
import cl.gasexpress.ventas.dto.VentaRequest;
import cl.gasexpress.ventas.dto.VentaResponse;
import cl.gasexpress.ventas.mapper.VentaMapper;
import cl.gasexpress.ventas.service.VentaStore;
import cl.gasexpress.ventas.service.VentaWorkflow;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/**
 * VentasController: API pública de compras (/api/ventas). POST crea una compra (requiere JWT + cabecera Idempotency-Key
 * con un UUID); GET lista las del usuario (el ADMIN ve todas); PUT .../estado solo ADMIN. El id del usuario sale del
 * JWT validado, nunca del cuerpo de la petición.
 */
@RestController
@RequestMapping("/api/ventas")
public class VentasController {
  private final VentaWorkflow workflow;
  private final VentaStore store;

  public VentasController(VentaWorkflow w, VentaStore s) {
    workflow = w;
    store = s;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public VentaResponse crear(
      @RequestHeader("Idempotency-Key") UUID key, @Valid @RequestBody VentaRequest f, @AuthenticationPrincipal Jwt jwt) {
    return VentaMapper.toResponse(workflow.comprar(key.toString(), Long.valueOf(jwt.getSubject()), f));
  }

  @GetMapping
  public List<VentaResponse> listar(@AuthenticationPrincipal Jwt jwt) {
    return store.listar(jwt).stream().map(VentaMapper::toResponse).toList();
  }

  @GetMapping("/{id}")
  public VentaResponse obtener(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    return VentaMapper.toResponse(store.obtener(id.toString(), jwt));
  }

  @PutMapping("/{id}/estado")
  public VentaResponse estado(@PathVariable UUID id, @Valid @RequestBody EstadoRequest e) {
    return VentaMapper.toResponse(store.estado(id.toString(), e.estado()));
  }
}
