package cl.gasexpress.productos.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

/**
 * ProductosControllerTest: prueba la API HTTP de productos (con seguridad real). Verifica los roles:
 * GET público; POST sin token = 401; POST con rol CLIENTE = 403; POST con ADMIN = 201; validación de campos = 400;
 * y que /internal exige la X-Internal-Key. Los tokens se simulan con jwt() (no hace falta el servicio Seguridad).
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProductosControllerTest {
  @Autowired MockMvc mvc;

  static final String CUERPO_OK =
      "{\"nombre\":\"Producto API Test\",\"categoria\":\"Gas\",\"precio\":1500,\"stock\":4,\"imagen\":\"/imagenes/a.jpg\",\"destacado\":false}";

  @Test
  void listarEsPublico() throws Exception {
    mvc.perform(get("/api/productos")).andExpect(status().isOk()).andExpect(jsonPath("$[0].nombre").exists());
  }

  @Test
  void crearSinTokenDa401() throws Exception {
    mvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content(CUERPO_OK)).andExpect(status().isUnauthorized());
  }

  @Test
  void crearComoClienteDa403() throws Exception {
    mvc.perform(post("/api/productos").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"))).contentType(MediaType.APPLICATION_JSON).content(CUERPO_OK))
        .andExpect(status().isForbidden());
  }

  @Test
  void crearComoAdminDa201() throws Exception {
    mvc.perform(post("/api/productos").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))).contentType(MediaType.APPLICATION_JSON).content(CUERPO_OK))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nombre").value("Producto API Test"));
  }

  @Test
  void datosInvalidosDan400ConDetalleDeCampos() throws Exception {
    String malo = "{\"nombre\":\"ab\",\"categoria\":\"Gas\",\"precio\":0,\"stock\":-1,\"imagen\":\"no-es-url\"}";
    mvc.perform(post("/api/productos").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))).contentType(MediaType.APPLICATION_JSON).content(malo))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos.nombre").exists());
  }

  @Test
  void obtenerInexistenteDa404() throws Exception {
    mvc.perform(get("/api/productos/987654")).andExpect(status().isNotFound());
  }

  @Test
  void eliminarComoAdminDa204() throws Exception {
    String creado = mvc.perform(post("/api/productos").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))).contentType(MediaType.APPLICATION_JSON)
            .content(CUERPO_OK.replace("Producto API Test", "Producto Para Borrar")))
        .andReturn().getResponse().getContentAsString();
    String id = creado.replaceAll(".*\"id\":(\\d+).*", "$1");
    mvc.perform(delete("/api/productos/" + id).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))).andExpect(status().isNoContent());
  }

  @Test
  void internoSinClaveDa403() throws Exception {
    mvc.perform(post("/internal/inventario/3f2504e0-4f89-11d3-9a0c-0305e82c3301").contentType(MediaType.APPLICATION_JSON).content("[{\"id\":1,\"cantidad\":1}]"))
        .andExpect(status().isForbidden());
  }

  @Test
  void internoConClaveDescuenta() throws Exception {
    mvc.perform(post("/internal/inventario/3f2504e0-4f89-11d3-9a0c-0305e82c3302").header("X-Internal-Key", "clave-de-prueba-interna-32-caracteres")
            .contentType(MediaType.APPLICATION_JSON).content("[{\"id\":5,\"cantidad\":1}]"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.subtotal").exists());
  }
}
