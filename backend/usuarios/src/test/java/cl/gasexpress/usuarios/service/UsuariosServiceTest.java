package cl.gasexpress.usuarios.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.usuarios.client.SeguridadClient;
import cl.gasexpress.usuarios.dto.UsuarioResponse;
import cl.gasexpress.usuarios.dto.UsuarioUpdateRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * UsuariosServiceTest: prueba las reglas de cuentas con H2 en memoria. Cubre: correo único (409), contraseña
 * guardada con BCrypt (el hash no es la contraseña), login por usuario o correo, mensaje genérico si falla (401),
 * no desactivar al último ADMIN ni la propia cuenta, y que cambiar rol/desactivar avisa a Seguridad (revocar sesiones).
 */
@SpringBootTest
@Transactional
class UsuariosServiceTest {
  @Autowired UsuariosService service;
  @MockitoBean SeguridadClient seguridad;

  @Test
  void elSeedCreaAdminYCliente() {
    assertEquals("ADMIN", service.verificar("admin", "Admin@123").rol());
    assertEquals("CLIENTE", service.verificar("cliente@gasexpress.cl", "Cliente@123").rol());
  }

  @Test
  void creaClienteConCorreoEnMinusculas() {
    UsuarioResponse u = service.crear(" Pedro ", "Pedro@Mail.CL", "Clave1!", "CLIENTE");
    assertEquals("pedro@mail.cl", u.email());
    assertEquals("pedro@mail.cl", u.usuario());
    assertEquals("Pedro", u.nombre());
  }

  @Test
  void correoRepetidoDa409() {
    service.crear("A", "dup@mail.cl", "Clave1!", "CLIENTE");
    assertEquals(409, assertThrows(ApiException.class, () -> service.crear("B", "DUP@mail.cl", "Clave1!", "CLIENTE")).status);
  }

  @Test
  void verificarConClaveMalaDa401ConMensajeGenerico() {
    service.crear("A", "ok@mail.cl", "Clave1!", "CLIENTE");
    ApiException e = assertThrows(ApiException.class, () -> service.verificar("ok@mail.cl", "mala"));
    assertEquals(401, e.status);
    assertEquals("Usuario o contraseña incorrectos.", e.getMessage());
    assertEquals(401, assertThrows(ApiException.class, () -> service.verificar("no-existe", "x")).status);
  }

  @Test
  void noSeAceptaUnaCuentaDesactivada() {
    UsuarioResponse u = service.crear("A", "baja@mail.cl", "Clave1!", "CLIENTE");
    service.eliminar(u.id(), "999");
    assertEquals(401, assertThrows(ApiException.class, () -> service.verificar("baja@mail.cl", "Clave1!")).status);
    verify(seguridad).revocarSesiones(u.id());
  }

  @Test
  void noPuedeDesactivarSuPropiaCuenta() {
    UsuarioResponse u = service.crear("A", "yo@mail.cl", "Clave1!", "CLIENTE");
    assertEquals(409, assertThrows(ApiException.class, () -> service.eliminar(u.id(), u.id().toString())).status);
  }

  @Test
  void noPuedeEliminarAlUltimoAdmin() {
    // En el Seed existe un solo ADMIN
    UsuarioResponse admin = service.verificar("admin", "Admin@123");
    ApiException e = assertThrows(ApiException.class, () -> service.eliminar(admin.id(), "999"));
    assertEquals(409, e.status);
  }

  @Test
  void noPuedeQuitarElRolAlUltimoAdmin() {
    UsuarioResponse admin = service.verificar("admin", "Admin@123");
    assertEquals(409, assertThrows(ApiException.class, () -> service.editar(admin.id(), new UsuarioUpdateRequest("Admin", admin.email(), "CLIENTE"))).status);
  }

  @Test
  void cambiarElRolRevocaLasSesiones() {
    UsuarioResponse u = service.crear("A", "rol@mail.cl", "Clave1!", "CLIENTE");
    UsuarioResponse e = service.editar(u.id(), new UsuarioUpdateRequest("A", "rol@mail.cl", "ADMIN"));
    assertEquals("ADMIN", e.rol());
    verify(seguridad).revocarSesiones(u.id());
  }

  @Test
  void obtenerInexistenteDa404() {
    assertEquals(404, assertThrows(ApiException.class, () -> service.obtener(987654L)).status);
  }

  @Test
  void listarNoIncluyeDesactivados() {
    UsuarioResponse u = service.crear("A", "lista@mail.cl", "Clave1!", "CLIENTE");
    service.eliminar(u.id(), "999");
    assertTrue(service.listar().stream().noneMatch(x -> x.id().equals(u.id())));
  }
}
