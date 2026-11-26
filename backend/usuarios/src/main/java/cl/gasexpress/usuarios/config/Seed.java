package cl.gasexpress.usuarios.config;

import cl.gasexpress.usuarios.model.Usuario;
import cl.gasexpress.usuarios.repository.UsuariosRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Seed (usuarios): datos iniciales. Si no existen, crea la cuenta admin (admin@gasexpress.cl / Admin@123, la misma
 * del frontend) y un cliente de prueba (cliente@gasexpress.cl / Cliente@123). Las contraseñas se pueden cambiar con
 * las variables ADMIN_PASSWORD y CLIENTE_PASSWORD.
 */
@Configuration
public class Seed {
  @Bean
  CommandLineRunner cargarUsuarios(
      UsuariosRepository r,
      BCryptPasswordEncoder encoder,
      @Value("${app.admin-password}") String admin,
      @Value("${app.cliente-password}") String cliente) {
    return args -> {
      crear(r, encoder, "admin", "Administrador", "admin@gasexpress.cl", admin, "ADMIN");
      crear(r, encoder, "cliente", "Cliente de prueba", "cliente@gasexpress.cl", cliente, "CLIENTE");
    };
  }

  private static void crear(
      UsuariosRepository r, BCryptPasswordEncoder e, String usuario, String nombre, String email, String pass, String rol) {
    if (r.existsByUsuario(usuario)) return;
    Usuario u = new Usuario();
    u.usuario = usuario;
    u.nombre = nombre;
    u.email = email;
    u.passwordHash = e.encode(pass);
    u.rol = rol;
    r.save(u);
  }
}
