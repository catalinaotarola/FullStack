package cl.gasexpress.seguridad.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.seguridad.client.UsuariosClient;
import cl.gasexpress.seguridad.dto.AuthResultado;
import cl.gasexpress.seguridad.dto.UsuarioResponse;
import cl.gasexpress.seguridad.security.JwtKeys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * AuthServiceTest: prueba la lógica de JWT y sesiones. El servicio Usuarios se SIMULA con Mockito (@MockitoBean),
 * así probamos Seguridad sola. Cubre: login emite un JWT RS256 verificable (sub, roles, issuer), el refresh token
 * se rota (el viejo deja de servir), logout y revocación cierran sesiones, y el hash del token es estable.
 */
@SpringBootTest
class AuthServiceTest {
  @Autowired AuthService service;
  @Autowired JwtKeys keys;
  @MockitoBean UsuariosClient usuarios;

  private final UsuarioResponse admin = new UsuarioResponse(1L, "admin", "Administrador", "admin@gasexpress.cl", "ADMIN");

  @Test
  void loginEmiteJwtFirmadoConRolesEIssuer() throws Exception {
    when(usuarios.verificar("admin", "Admin123!")).thenReturn(admin);
    AuthResultado r = service.login(" admin ", "Admin123!");
    var jwt = keys.decoder("gasexpress-seguridad").decode(r.sesion().accessToken());
    assertEquals("1", jwt.getSubject());
    assertEquals(java.util.List.of("ADMIN"), jwt.getClaimAsStringList("roles"));
    assertTrue(jwt.getAudience().contains("gasexpress-api"));
    assertEquals(900, r.sesion().expiresIn());
    assertNotNull(r.refresh());
  }

  @Test
  void loginConCredencialesMalasPropagaElError() {
    when(usuarios.verificar("x", "y")).thenThrow(new ApiException(401, "Usuario o contraseña incorrectos."));
    assertEquals(401, assertThrows(ApiException.class, () -> service.login("x", "y")).status);
  }

  @Test
  void refreshRotaElToken() {
    when(usuarios.verificar("admin", "Admin123!")).thenReturn(admin);
    when(usuarios.obtener(1L)).thenReturn(admin);
    AuthResultado inicial = service.login("admin", "Admin123!");
    AuthResultado nuevo = service.refresh(inicial.refresh());
    assertNotEquals(inicial.refresh(), nuevo.refresh());
    assertEquals(401, assertThrows(ApiException.class, () -> service.refresh(inicial.refresh())).status, "El token viejo ya no sirve");
  }

  @Test
  void refreshSinTokenDa401() {
    assertEquals(401, assertThrows(ApiException.class, () -> service.refresh(null)).status);
    assertEquals(401, assertThrows(ApiException.class, () -> service.refresh("token-inventado")).status);
  }

  @Test
  void logoutInvalidaElRefresh() {
    when(usuarios.verificar("admin", "Admin123!")).thenReturn(admin);
    AuthResultado r = service.login("admin", "Admin123!");
    service.logout(r.refresh());
    assertEquals(401, assertThrows(ApiException.class, () -> service.refresh(r.refresh())).status);
  }

  @Test
  void revocarCierraTodasLasSesionesDelUsuario() {
    when(usuarios.verificar("admin", "Admin123!")).thenReturn(admin);
    AuthResultado a = service.login("admin", "Admin123!");
    AuthResultado b = service.login("admin", "Admin123!");
    service.revocar(1L);
    assertThrows(ApiException.class, () -> service.refresh(a.refresh()));
    assertThrows(ApiException.class, () -> service.refresh(b.refresh()));
  }

  @Test
  void elHashEsEstableYNoEsElTokenEnClaro() {
    assertEquals(AuthService.hash("abc"), AuthService.hash("abc"));
    assertNotEquals("abc", AuthService.hash("abc"));
    assertEquals(64, AuthService.hash("abc").length());
  }
}
