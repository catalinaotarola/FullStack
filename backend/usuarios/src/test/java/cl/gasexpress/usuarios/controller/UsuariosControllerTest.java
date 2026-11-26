package cl.gasexpress.usuarios.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import cl.gasexpress.usuarios.client.SeguridadClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * UsuariosControllerTest: prueba la API /api/usuarios (solo ADMIN) y /internal/usuarios (solo con X-Internal-Key).
 * Verifica 401 sin token, 403 con rol CLIENTE, listado sin contraseñas, validación 400 y el flujo interno de login.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UsuariosControllerTest {
  @Autowired MockMvc mvc;
  @MockitoBean SeguridadClient seguridad;

  static final String CLAVE = "clave-de-prueba-interna-32-caracteres";

  @Test
  void listarSinTokenDa401() throws Exception {
    mvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
  }

  @Test
  void listarComoClienteDa403() throws Exception {
    mvc.perform(get("/api/usuarios").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE")))).andExpect(status().isForbidden());
  }

  @Test
  void listarComoAdminNoExponeContrasenas() throws Exception {
    mvc.perform(get("/api/usuarios").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].usuario").exists())
        .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
  }

  @Test
  void crearComoAdminDa201() throws Exception {
    mvc.perform(post("/api/usuarios").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nombre\":\"Luis\",\"email\":\"luis.api@mail.cl\",\"contrasena\":\"Clave1!\",\"rol\":\"CLIENTE\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.rol").value("CLIENTE"));
  }

  @Test
  void contrasenaDebilDa400() throws Exception {
    mvc.perform(post("/api/usuarios").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nombre\":\"Luis\",\"email\":\"luis2@mail.cl\",\"contrasena\":\"abc\",\"rol\":\"CLIENTE\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos.contrasena").exists());
  }

  @Test
  void internoSinClaveDa403() throws Exception {
    mvc.perform(post("/internal/usuarios/verificar").contentType(MediaType.APPLICATION_JSON).content("{\"usuario\":\"admin\",\"contrasena\":\"Admin@123\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void internoVerificaCredencialesDelSeed() throws Exception {
    mvc.perform(post("/internal/usuarios/verificar").header("X-Internal-Key", CLAVE).contentType(MediaType.APPLICATION_JSON)
            .content("{\"usuario\":\"admin\",\"contrasena\":\"Admin@123\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.rol").value("ADMIN"));
  }

  @Test
  void internoCredencialesMalasDan401() throws Exception {
    mvc.perform(post("/internal/usuarios/verificar").header("X-Internal-Key", CLAVE).contentType(MediaType.APPLICATION_JSON)
            .content("{\"usuario\":\"admin\",\"contrasena\":\"mala\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void internoRegistraClientes() throws Exception {
    mvc.perform(post("/internal/usuarios").header("X-Internal-Key", CLAVE).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nombre\":\"Nuevo\",\"email\":\"nuevo.int@mail.cl\",\"contrasena\":\"Clave1!\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.rol").value("CLIENTE"));
  }
}
