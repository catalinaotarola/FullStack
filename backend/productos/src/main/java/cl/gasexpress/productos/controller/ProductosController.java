package cl.gasexpress.productos.controller;

import cl.gasexpress.productos.dto.ProductoRequest;
import cl.gasexpress.productos.dto.ProductoResponse;
import cl.gasexpress.productos.service.ProductosService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * ProductosController: API pública del catálogo (/api/productos). Ver (GET) es público; crear, editar y eliminar
 * exigen rol ADMIN (lo decide SecurityConfig). Solo traduce HTTP y delega en ProductosService.
 */
@RestController
@RequestMapping("/api/productos")
public class ProductosController {
  private final ProductosService service;

  public ProductosController(ProductosService s) {
    service = s;
  }

  @GetMapping
  public List<ProductoResponse> listar() {
    return service.listar();
  }

  @GetMapping("/{id}")
  public ProductoResponse obtener(@PathVariable Long id) {
    return service.obtener(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ProductoResponse crear(@Valid @RequestBody ProductoRequest f) {
    return service.guardar(null, f);
  }

  @PutMapping("/{id}")
  public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest f) {
    return service.guardar(id, f);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void eliminar(@PathVariable Long id) {
    service.eliminar(id);
  }
}
