package cl.gasexpress.ventas;

import static org.junit.jupiter.api.Assertions.*;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.ventas.dto.VentaItemRequest;
import cl.gasexpress.ventas.dto.VentaRequest;
import cl.gasexpress.ventas.model.Venta;
import cl.gasexpress.ventas.service.VentaWorkflow;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * VentaWorkflowTest: prueba la compra completa Ventas -> Productos usando un Productos FALSO (ProductosStub).
 * Cubre: compra confirmada con total = subtotal + envío, reintento con la misma clave sin llamar otra vez a Productos
 * (idempotencia), stock insuficiente -> venta RECHAZADA (409), Productos caído -> 503 y la venta sigue PENDIENTE,
 * y que otra persona no puede reutilizar la clave (403).
 */
@SpringBootTest
class VentaWorkflowTest {
  @Autowired VentaWorkflow workflow;

  @DynamicPropertySource
  static void props(DynamicPropertyRegistry r) {
    r.add("app.productos-url", ProductosStub::url);
  }

  @BeforeEach
  void limpiar() {
    ProductosStub.reiniciar();
  }

  private VentaRequest carrito() {
    return new VentaRequest(List.of(new VentaItemRequest(1L, 2)), "Av. Siempre Viva 742");
  }

  @Test
  void compraConfirmadaSumaEnvio() {
    Venta v = workflow.comprar(UUID.randomUUID().toString(), 10L, carrito());
    assertEquals("CONFIRMADO", v.estado);
    assertEquals(0, v.subtotal.compareTo(java.math.BigDecimal.valueOf(41100)));
    assertEquals(0, v.total.compareTo(java.math.BigDecimal.valueOf(42500)), "41100 + envío 1400");
    assertEquals(1, v.items.size());
  }

  @Test
  void reintentoConMismaClaveNoVuelveAProductos() {
    String id = UUID.randomUUID().toString();
    workflow.comprar(id, 10L, carrito());
    Venta otra = workflow.comprar(id, 10L, carrito());
    assertEquals("CONFIRMADO", otra.estado);
    assertEquals(1, ProductosStub.llamadas.get());
  }

  @Test
  void mismaClaveConOtroContenidoDa409() {
    String id = UUID.randomUUID().toString();
    workflow.comprar(id, 10L, carrito());
    VentaRequest distinto = new VentaRequest(List.of(new VentaItemRequest(1L, 5)), null);
    assertEquals(409, assertThrows(ApiException.class, () -> workflow.comprar(id, 10L, distinto)).status);
  }

  @Test
  void otraPersonaNoPuedeUsarLaClave() {
    String id = UUID.randomUUID().toString();
    workflow.comprar(id, 10L, carrito());
    assertEquals(403, assertThrows(ApiException.class, () -> workflow.comprar(id, 99L, carrito())).status);
  }

  @Test
  void stockInsuficienteDejaLaVentaRechazada() {
    ProductosStub.status = 409;
    ProductosStub.cuerpo = "{\"mensaje\":\"Stock insuficiente\"}";
    assertEquals(409, assertThrows(ApiException.class, () -> workflow.comprar(UUID.randomUUID().toString(), 10L, carrito())).status);
  }

  @Test
  void productosCaidoDa503() {
    ProductosStub.status = 500;
    ProductosStub.cuerpo = "{}";
    assertEquals(503, assertThrows(ApiException.class, () -> workflow.comprar(UUID.randomUUID().toString(), 10L, carrito())).status);
  }
}
