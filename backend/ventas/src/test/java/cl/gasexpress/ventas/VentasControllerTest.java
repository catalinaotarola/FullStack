package cl.gasexpress.ventas;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * VentasControllerTest: prueba la API /api/ventas con seguridad real y Productos simulado (ProductosStub).
 * Verifica: 401 sin token, crear compra (201) con Idempotency-Key, 400 con carrito vacío o sin clave, listar las propias,
 * y que cambiar el estado solo lo puede hacer un ADMIN (403 para CLIENTE).
 */
@SpringBootTest
@AutoConfigureMockMvc
class VentasControllerTest {
  @Autowired MockMvc mvc;

  @DynamicPropertySource
  static void props(DynamicPropertyRegistry r) {
    r.add("app.productos-url", ProductosStub::url);
  }

  @BeforeEach
  void limpiar() {
    ProductosStub.reiniciar();
  }

  static final String CARRITO = "{\"items\":[{\"id\":1,\"cantidad\":2}],\"direccion\":\"Calle 123\"}";

  private org.springframework.test.web.servlet.request.RequestPostProcessor cliente() {
    return jwt().jwt(j -> j.subject("20")).authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"));
  }

  private org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
    return jwt().jwt(j -> j.subject("1").claim("roles", java.util.List.of("ADMIN"))).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
  }

  @Test
  void sinTokenDa401() throws Exception {
    mvc.perform(get("/api/ventas")).andExpect(status().isUnauthorized());
  }

  @Test
  void crearCompraDa201ConTotal() throws Exception {
    mvc.perform(post("/api/ventas").with(cliente()).header("Idempotency-Key", UUID.randomUUID().toString()).contentType(MediaType.APPLICATION_JSON).content(CARRITO))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.estado").value("CONFIRMADO"))
        .andExpect(jsonPath("$.total").value(42500));
  }

  @Test
  void sinIdempotencyKeyDa400() throws Exception {
    mvc.perform(post("/api/ventas").with(cliente()).contentType(MediaType.APPLICATION_JSON).content(CARRITO)).andExpect(status().isBadRequest());
  }

  @Test
  void carritoVacioDa400() throws Exception {
    mvc.perform(post("/api/ventas").with(cliente()).header("Idempotency-Key", UUID.randomUUID().toString()).contentType(MediaType.APPLICATION_JSON).content("{\"items\":[]}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void listarDevuelveSoloLasDelUsuario() throws Exception {
    mvc.perform(post("/api/ventas").with(cliente()).header("Idempotency-Key", UUID.randomUUID().toString()).contentType(MediaType.APPLICATION_JSON).content(CARRITO));
    mvc.perform(get("/api/ventas").with(cliente())).andExpect(status().isOk()).andExpect(jsonPath("$[0].usuarioId").value(20));
  }

  @Test
  void clienteNoPuedeCambiarEstado() throws Exception {
    mvc.perform(put("/api/ventas/" + UUID.randomUUID() + "/estado").with(cliente()).contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENVIADO\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void adminCambiaEstadoYAvanzaElFlujo() throws Exception {
    String id = UUID.randomUUID().toString();
    mvc.perform(post("/api/ventas").with(cliente()).header("Idempotency-Key", id).contentType(MediaType.APPLICATION_JSON).content(CARRITO)).andExpect(status().isCreated());
    mvc.perform(put("/api/ventas/" + id + "/estado").with(admin()).contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENVIADO\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.estado").value("ENVIADO"));
  }

  @Test
  void estadoInvalidoDa400() throws Exception {
    mvc.perform(put("/api/ventas/" + UUID.randomUUID() + "/estado").with(admin()).contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"INVENTADO\"}"))
        .andExpect(status().isBadRequest());
  }
}
