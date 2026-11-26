package cl.gasexpress.usuarios.model;

import jakarta.persistence.*;

/**
 * Usuario: entidad JPA = una fila de la tabla "usuarios". Guarda el hash BCrypt de la contraseña (nunca la contraseña),
 * el rol (ADMIN o CLIENTE) y "activo" (borrado lógico: al eliminar solo se desactiva).
 */
@Entity
@Table(name = "usuarios")
public class Usuario {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @Column(nullable = false, unique = true)
  public String usuario;

  @Column(nullable = false)
  public String nombre;

  @Column(nullable = false, unique = true)
  public String email;

  @Column(nullable = false)
  public String passwordHash;

  @Column(nullable = false)
  public String rol = "CLIENTE";

  public boolean activo = true;

  public Usuario() {}
}
