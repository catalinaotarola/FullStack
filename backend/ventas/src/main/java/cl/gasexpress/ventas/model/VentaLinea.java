package cl.gasexpress.ventas.model;

import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

/** VentaLinea: una línea de la venta (producto, nombre, precio pagado y cantidad). @Embeddable = vive dentro de la tabla venta_items. */
@Embeddable
public class VentaLinea {
  public Long productoId;
  public String nombre;
  public BigDecimal precio;
  public int cantidad;

  protected VentaLinea() {}

  public VentaLinea(Long id, String name, BigDecimal price, int qty) {
    productoId = id;
    nombre = name;
    precio = price;
    cantidad = qty;
  }
}
