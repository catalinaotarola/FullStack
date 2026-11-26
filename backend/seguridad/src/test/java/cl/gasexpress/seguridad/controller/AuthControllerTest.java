package cl.gasexpress.seguridad.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import cl.gasexpress.seguridad.client.UsuariosClient;
import cl.gasexpress.seguridad.dto.UsuarioResponse;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * AuthControllerTest: prueba los endpoints /api/auth. Verifica: login entrega JWT + cookie httpOnly gx_refresh
 * (SameSite=Strict), exige X-Requested-With, valida campos, refresh con cookie, /me exige token, jwks es público y
 * /internal exige la clave. Usuarios se simula con @MockitoBean.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {
  @Autowired MockMvc mvc;
  @MockitoBean UsuariosClient usuarios;

  private final UsuarioResponse cliente = new UsuarioResponse(7L, "ana", "Ana", "ana@mail.cl", "CLIENTE");
  private static final String LOGIN = "{\"usuario\":\"ana\",\"contrasena\":\"Clave1!\"}";

  @Test
  void loginCorrectoDevuelveTokenYCookieSegura() throws Exception {
    when(usuarios.verificar("ana", "Clave1!")).thenReturn(cliente);
    mvc.perform(post("/api/auth/login").header("X-Requested-With", "GasExpress").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").exists())
        .andExpect(jsonPath("$.usuario.rol").value("CLIENTE"))
        .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.allOf(
            org.hamcrest.Matchers.containsString("gx_refresh="),
            org.hamcrest.Matchers.containsString("HttpOnly"),
            org.hamcrest.Matchers.containsString("SameSite=Strict"))));
  }

  @Test
  void loginSinCabeceraXRequestedWithDa403() throws Exception {
    mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN)).andExpect(status().isForbidden());
  }

  @Test
  void loginConOrigenNoPermitidoDa403() throws Exception {
    mvc.perform(post("/api/auth/login").header("X-Requested-With", "GasExpress").header("Origin", "http://malo.com")
            .contentType(MediaType.APPLICATION_JSON).content(LOGIN))
        .andExpect(status().isForbidden());
  }

  @Test
  void loginConCamposVaciosDa400() throws Exception {
    mvc.perform(post("/api/auth/login").header("X-Requested-With", "GasExpress").contentType(MediaType.APPLICATION_JSON).content("{\"usuario\":\"\",\"contrasena\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos.usuario").exists());
  }

  @Test
  void refreshSinCookieDa401() throws Exception {
    mvc.perform(post("/api/auth/refresh").header("X-Requested-With", "GasExpress")).andExpect(status().isUnauthorized());
  }

  @Test
  void refreshConCookieValidaRenuevaElToken() throws Exception {
    when(usuarios.verificar("ana", "Clave1!")).thenReturn(cliente);
    when(usuarios.obtener(7L)).thenReturn(cliente);
    String set = mvc.perform(post("/api/auth/login").header("X-Requested-With", "GasExpress").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
        .andReturn().getResponse().getHeader("Set-Cookie");
    String valor = set.substring(set.indexOf('=') + 1, set.indexOf(';'));
    mvc.perform(post("/api/auth/refresh").header("X-Requested-With", "GasExpress").cookie(new Cookie("gx_refresh", valor)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").exists());
  }

  @Test
  void meSinTokenDa401() throws Exception {
    mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
  }

  @Test
  void meConTokenDevuelveElPerfil() throws Exception {
    when(usuarios.verificar("ana", "Clave1!")).thenReturn(cliente);
    when(usuarios.obtener(7L)).thenReturn(cliente);
    String cuerpo = mvc.perform(post("/api/auth/login").header("X-Requested-With", "GasExpress").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
        .andReturn().getResponse().getContentAsString();
    String token = cuerpo.replaceAll(".*\"accessToken\":\"([^\"]+)\".*", "$1");
    mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.usuario").value("ana"));
  }

  @Test
  void jwksEsPublicoYTieneLlavePublica() throws Exception {
    mvc.perform(get("/api/auth/jwks")).andExpect(status().isOk()).andExpect(jsonPath("$.keys[0].kty").value("RSA"))
        .andExpect(jsonPath("$.keys[0].d").doesNotExist());
  }

  @Test
  void logoutDa204() throws Exception {
    mvc.perform(post("/api/auth/logout").header("X-Requested-With", "GasExpress")).andExpect(status().isNoContent());
  }

  @Test
  void internoSinClaveDa403() throws Exception {
    mvc.perform(delete("/internal/sesiones/7")).andExpect(status().isForbidden());
  }

  @Test
  void internoConClaveRevocaSesiones() throws Exception {
    mvc.perform(delete("/internal/sesiones/7").header("X-Internal-Key", "clave-de-prueba-interna-32-caracteres")).andExpect(status().isNoContent());
  }
}
