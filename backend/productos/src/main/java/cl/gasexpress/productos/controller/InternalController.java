package cl.gasexpress.productos.controller;

import cl.gasexpress.common.security.InternalKeys;
import cl.gasexpress.productos.dto.InventarioItemRequest;
import cl.gasexpress.productos.dto.InventarioResponse;
import cl.gasexpress.productos.service.ProductosService;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

/**
 * InternalController (productos): endpoint SOLO para el microservicio Ventas: POST /internal/inventario/{ventaId}.
 * Descuenta stock y devuelve el comprobante. No está en el Gateway y exige la cabecera X-Internal-Key.
 */
@Hidden
@RestController
@RequestMapping("/internal/inventario")
public class InternalController {
  private final ProductosService service;
  private final String key;

  public InternalController(ProductosService s, @Value("${app.internal-key}") String k) {
    service = s;
    key = k;
  }

  @PostMapping("/{ventaId}")
  public InventarioResponse descontar(
      @PathVariable UUID ventaId,
      @RequestHeader(value = "X-Internal-Key", defaultValue = "") String provided,
      @RequestBody List<InventarioItemRequest> items) {
    InternalKeys.exigir(key, provided);
    return service.descontar(ventaId.toString(), items);
  }
}
