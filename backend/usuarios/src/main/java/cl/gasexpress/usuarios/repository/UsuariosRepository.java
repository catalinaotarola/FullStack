package cl.gasexpress.usuarios.repository;

import cl.gasexpress.usuarios.model.Usuario;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

/** UsuariosRepository: acceso a la tabla usuarios. Spring Data genera el SQL a partir de los nombres de los métodos. */
@org.springframework.stereotype.Repository
public interface UsuariosRepository extends JpaRepository<Usuario, Long> {
  Optional<Usuario> findByUsuario(String usuario);

  Optional<Usuario> findByEmail(String email);

  boolean existsByUsuario(String usuario);

  boolean existsByEmail(String email);

  long countByRolAndActivoTrue(String rol);
}
