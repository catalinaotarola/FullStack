package cl.gasexpress.ventas;

import static org.junit.jupiter.api.Assertions.*;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.ventas.dto.InventarioLineaResponse;
import cl.gasexpress.ventas.dto.InventarioResponse;
import cl.gasexpress.ventas.dto.VentaItemRequest;
import cl.gasexpress.ventas.dto.VentaRequest;
import cl.gasexpress.ventas.model.Venta;
import cl.gasexpress.ventas.service.VentaStore;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * VentaStoreTest: prueba la capa de base de datos de Ventas. Cubre: crear PENDIENTE, confirmar (total = subtotal + envío),
 * permisos de lectura (cliente solo ve lo suyo, ADMIN ve todo) y las transiciones de estado válidas
 * (CONFIRMADO -> ENVIADO -> ENTREGADO; cualquier otra = 409).
 */
@SpringBootTest
class VentaStoreTest {
  @Autowired VentaStore store;

  private VentaRequest form() {
    return new VentaRequest(List.of(new VentaItemRequest(1L, 1)), "  Calle 1  ");
  }

  private Jwt token(String sub, String rol) {
    return Jwt.withTokenValue("t").header("alg", "none").subject(sub).claim("roles", List.of(rol))
        .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
  }

  private Venta confirmada(Long user) {
    String id = UUID.randomUUID().toString();
    store.iniciar(id, user, form());
    return store.confirmar(id, new InventarioResponse(List.of(new InventarioLineaResponse(1L, "Gas", BigDecimal.valueOf(1000), 1)), BigDecimal.valueOf(1000)));
  }

  @Test
  void iniciarCreaVentaPendienteYLimpiaLaDireccion() {
    Venta v = store.iniciar(UUID.randomUUID().toString(), 5L, form());
    assertEquals("PENDIENTE", v.estado);
    assertEquals("Calle 1", v.direccion);
  }

  @Test
  void confirmarCalculaTotalConEnvio() {
    Venta v = confirmada(5L);
    assertEquals("CONFIRMADO", v.estado);
    assertEquals(0, v.total.compareTo(BigDecimal.valueOf(2400)));
  }

  @Test
  void clienteSoloVeSusVentas() {
    Venta v = confirmada(5L);
    assertEquals(403, assertThrows(ApiException.class, () -> store.obtener(v.id, token("6", "CLIENTE"))).status);
    assertEquals(v.id, store.obtener(v.id, token("5", "CLIENTE")).id);
    assertEquals(v.id, store.obtener(v.id, token("1", "ADMIN")).id, "El ADMIN ve cualquier venta");
  }

  @Test
  void listarFiltraPorUsuarioSalvoAdmin() {
    confirmada(77L);
    assertTrue(store.listar(token("77", "CLIENTE")).stream().allMatch(x -> x.usuarioId.equals(77L)));
    assertTrue(store.listar(token("1", "ADMIN")).size() >= 1);
  }

  @Test
  void flujoDeEstadosValido() {
    Venta v = confirmada(5L);
    assertEquals("ENVIADO", store.estado(v.id, "ENVIADO").estado);
    assertEquals("ENTREGADO", store.estado(v.id, "ENTREGADO").estado);
  }

  @Test
  void saltarseUnEstadoDa409() {
    Venta v = confirmada(5L);
    assertEquals(409, assertThrows(ApiException.class, () -> store.estado(v.id, "ENTREGADO")).status);
  }

  @Test
  void ventaInexistenteDa404() {
    assertEquals(404, assertThrows(ApiException.class, () -> store.estado(UUID.randomUUID().toString(), "ENVIADO")).status);
  }
}
