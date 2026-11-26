package cl.gasexpress.productos.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Producto: entidad JPA = una fila de la tabla "productos" (precio y stock ACTUALES). "nombreClave" es el nombre
 * normalizado (sin tildes/mayúsculas) y es único: así no se repiten productos. "activo=false" = borrado lógico.
 * Tiene campos internos (nombreClave, activo) que ProductoResponse no expone.
 */
@Entity
@Table(name = "productos")
public class Producto {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @Column(nullable = false)
  public String nombre;

  @Column(nullable = false, unique = true)
  public String nombreClave;

  @Column(nullable = false)
  public String categoria;

  @Column(nullable = false, precision = 14, scale = 2)
  public BigDecimal precio;

  public int stock;

  @Column(length = 2048)
  public String imagen;

  public boolean destacado = false;

  public boolean activo = true;

  public Producto() {}
}
