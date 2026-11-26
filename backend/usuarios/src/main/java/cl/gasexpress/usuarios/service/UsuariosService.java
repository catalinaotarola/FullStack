package cl.gasexpress.usuarios.service;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.usuarios.client.SeguridadClient;
import cl.gasexpress.usuarios.dto.*;
import cl.gasexpress.usuarios.model.Usuario;
import cl.gasexpress.usuarios.repository.UsuariosRepository;
import java.util.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UsuariosService: reglas de negocio de las cuentas. Crear (correo único, contraseña con BCrypt), listar, editar,
 * desactivar (nunca el último ADMIN ni la propia cuenta) y verificar credenciales para Seguridad.
 * Al cambiar rol o desactivar, avisa a Seguridad para cerrar las sesiones de esa persona.
 */
@Service
public class UsuariosService {
  private final UsuariosRepository repo;
  private final BCryptPasswordEncoder passwords;
  private final SeguridadClient seguridad;

  public UsuariosService(UsuariosRepository r, BCryptPasswordEncoder p, SeguridadClient s) {
    repo = r;
    passwords = p;
    seguridad = s;
  }

  public static UsuarioResponse vista(Usuario u) {
    return new UsuarioResponse(u.id, u.usuario, u.nombre, u.email, u.rol);
  }

  public List<UsuarioResponse> listar() {
    return repo.findAll().stream().filter(u -> u.activo).map(UsuariosService::vista).toList();
  }
  public List<UsuarioResponse> listarDesactivados() {
    return repo.findAll().stream()
            .filter(u -> !u.activo)
            .map(UsuariosService::vista)
            .toList();
}

  public UsuarioResponse obtener(Long id) {
    return vista(buscar(id));
  }

  /** Crea una cuenta. El nombre de usuario es el correo en minúsculas. */
  @Transactional
  public UsuarioResponse crear(String nombre, String email, String contrasena, String rol) {
    String mail = email.trim().toLowerCase(Locale.ROOT);
    if (repo.existsByEmail(mail) || repo.existsByUsuario(mail))
      throw new ApiException(409, "Ya existe una cuenta con este correo.");
    Usuario u = new Usuario();
    u.usuario = mail;
    u.nombre = nombre.trim();
    u.email = mail;
    u.passwordHash = passwords.encode(contrasena);
    u.rol = rol;
    return vista(repo.save(u));
  }

  /** Comprueba credenciales (usuario o correo + contraseña). Mensaje genérico para no revelar qué falló. */
  public UsuarioResponse verificar(String identificador, String contrasena) {
    String id = identificador.trim().toLowerCase(Locale.ROOT);
    Usuario u =
        repo.findByUsuario(id)
            .or(() -> repo.findByEmail(id))
            .filter(x -> x.activo && passwords.matches(contrasena, x.passwordHash))
            .orElseThrow(() -> new ApiException(401, "Usuario o contraseña incorrectos."));
    return vista(u);
  }

  @Transactional
  public UsuarioResponse editar(Long id, UsuarioUpdateRequest e) {
    Usuario u = buscar(id);
    if (u.rol.equals("ADMIN") && !e.rol().equals("ADMIN") && repo.countByRolAndActivoTrue("ADMIN") <= 1)
      throw new ApiException(409, "Debe existir al menos un administrador.");
    String mail = e.email().trim().toLowerCase(Locale.ROOT);
    if (!mail.equals(u.email) && repo.existsByEmail(mail))
      throw new ApiException(409, "Ya existe una cuenta con este correo.");
    boolean cambiaRol = !u.rol.equals(e.rol());
    u.nombre = e.nombre().trim();
    u.email = mail;
    u.rol = e.rol();
    Usuario guardado = repo.save(u);
    if (cambiaRol) seguridad.revocarSesiones(id);
    return vista(guardado);
  }

  @Transactional
  public void eliminar(Long id, String actorId) {
    Usuario u = buscar(id);
    if (id.toString().equals(actorId)) throw new ApiException(409, "No puedes desactivar tu propia cuenta.");
    if (u.rol.equals("ADMIN") && repo.countByRolAndActivoTrue("ADMIN") <= 1)
      throw new ApiException(409, "No puedes eliminar el último administrador.");
    u.activo = false;
    repo.save(u);
    seguridad.revocarSesiones(id);
  }
  @Transactional
public UsuarioResponse reactivar(Long id) {
    Usuario u = repo.findById(id)
            .orElseThrow(() -> new ApiException(404, "Usuario no encontrado."));

    if (u.activo) {
        throw new ApiException(409, "La cuenta ya está activa.");
    }

    u.activo = true;
    return vista(repo.save(u));
}

  private Usuario buscar(Long id) {
    return repo.findById(id).filter(u -> u.activo).orElseThrow(() -> new ApiException(404, "Usuario no encontrado."));
  }
}
