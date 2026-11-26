package cl.gasexpress.productos.service;

import static org.junit.jupiter.api.Assertions.*;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.productos.dto.InventarioItemRequest;
import cl.gasexpress.productos.dto.InventarioResponse;
import cl.gasexpress.productos.dto.ProductoRequest;
import cl.gasexpress.productos.dto.ProductoResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * ProductosServiceTest: prueba las reglas de negocio de ProductosService con una base H2 en memoria.
 * Cubre: CRUD, nombre único (409), borrado lógico, y la operación "descontar" (stock, idempotencia, validaciones).
 * Cada test es @Transactional: al terminar se deshace, así los tests no se afectan entre sí.
 */
@SpringBootTest
@Transactional
class ProductosServiceTest {
  @Autowired ProductosService service;

  private ProductoRequest req(String nombre, int precio, int stock) {
    return new ProductoRequest(nombre, "Gas", BigDecimal.valueOf(precio), stock, "/imagenes/x.jpg", false);
  }

  @Test
  void listaLosProductosIniciales() {
    assertTrue(service.listar().size() >= 6, "El Seed debe cargar los 6 productos base");
  }

  @Test
  void creaYObtieneUnProducto() {
    ProductoResponse creado = service.guardar(null, req("Cilindro 45 Kg", 50000, 3));
    assertNotNull(creado.id());
    assertEquals("Cilindro 45 Kg", service.obtener(creado.id()).nombre());
  }

  @Test
  void noPermiteNombreRepetidoSinImportarTildesNiMayusculas() {
    service.guardar(null, req("Válvula Premium", 1000, 1));
    ApiException e = assertThrows(ApiException.class, () -> service.guardar(null, req("valvula premium", 1000, 1)));
    assertEquals(409, e.status);
  }

  @Test
  void editaUnProductoExistente() {
    ProductoResponse p = service.guardar(null, req("Adaptador X", 1000, 1));
    ProductoResponse editado = service.guardar(p.id(), req("Adaptador X", 2000, 9));
    assertEquals(0, BigDecimal.valueOf(2000).compareTo(editado.precio()));
    assertEquals(9, editado.stock());
  }

  @Test
  void editarUnoInexistenteDa404() {
    ApiException e = assertThrows(ApiException.class, () -> service.guardar(999999L, req("Nada", 1000, 1)));
    assertEquals(404, e.status);
  }

  @Test
  void eliminarEsLogicoYLiberaElNombre() {
    ProductoResponse p = service.guardar(null, req("Producto Temporal", 1000, 1));
    service.eliminar(p.id());
    assertEquals(404, assertThrows(ApiException.class, () -> service.obtener(p.id())).status);
    assertDoesNotThrow(() -> service.guardar(null, req("Producto Temporal", 1000, 1)));
  }

  @Test
  void descontarRestaStockYCalculaSubtotalConPrecioVigente() {
    ProductoResponse p = service.guardar(null, req("Gas Prueba", 1000, 10));
    InventarioResponse r = service.descontar(UUID.randomUUID().toString(), List.of(new InventarioItemRequest(p.id(), 3)));
    assertEquals(0, BigDecimal.valueOf(3000).compareTo(r.subtotal()));
    assertEquals(7, service.obtener(p.id()).stock());
  }

  @Test
  void descontarConStockInsuficienteDa409() {
    ProductoResponse p = service.guardar(null, req("Gas Escaso", 1000, 1));
    ApiException e = assertThrows(ApiException.class, () -> service.descontar(UUID.randomUUID().toString(), List.of(new InventarioItemRequest(p.id(), 2))));
    assertEquals(409, e.status);
  }

  @Test
  void reintentarLaMismaVentaNoDescuentaDosVeces() {
    ProductoResponse p = service.guardar(null, req("Gas Idempotente", 1000, 10));
    String venta = UUID.randomUUID().toString();
    List<InventarioItemRequest> items = List.of(new InventarioItemRequest(p.id(), 4));
    InventarioResponse a = service.descontar(venta, items);
    InventarioResponse b = service.descontar(venta, items);
    assertEquals(a.subtotal(), b.subtotal());
    assertEquals(6, service.obtener(p.id()).stock(), "El stock solo baja una vez");
  }

  @Test
  void mismaVentaConOtrosProductosDa409() {
    ProductoResponse p = service.guardar(null, req("Gas Huella", 1000, 10));
    String venta = UUID.randomUUID().toString();
    service.descontar(venta, List.of(new InventarioItemRequest(p.id(), 1)));
    ApiException e = assertThrows(ApiException.class, () -> service.descontar(venta, List.of(new InventarioItemRequest(p.id(), 2))));
    assertEquals(409, e.status);
  }

  @Test
  void rechazaListasInvalidas() {
    String v = UUID.randomUUID().toString();
    assertEquals(400, assertThrows(ApiException.class, () -> service.descontar(v, List.of())).status);
    assertEquals(400, assertThrows(ApiException.class, () -> service.descontar(v, List.of(new InventarioItemRequest(1L, 0)))).status);
    assertEquals(400, assertThrows(ApiException.class, () -> service.descontar(v, List.of(new InventarioItemRequest(1L, 1), new InventarioItemRequest(1L, 2)))).status);
  }

  @Test
  void normalizarQuitaTildesYMayusculas() {
    assertEquals("valvula", ProductosService.normalizar("  VÁLVULA "));
  }
}
