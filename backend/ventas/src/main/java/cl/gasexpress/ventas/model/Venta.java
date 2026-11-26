package cl.gasexpress.ventas.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/**
 * Venta: entidad JPA = tabla "ventas". El id es el UUID de la Idempotency-Key que manda React. "usuarioId" apunta a una
 * cuenta del servicio Usuarios (solo el número: no hay JOIN entre bases). "items" se guarda en la tabla "venta_items"
 * con @ElementCollection y cada línea conserva el PRECIO DE COMPRA aunque el catálogo cambie después.
 */
@Entity
@Table(name = "ventas")
public class Venta {
  @Id public String id;
  public Long usuarioId;

  @Column(length = 64)
  public String huella;

  public String estado = "PENDIENTE";
  public Instant creado = Instant.now();

  @Column(length = 400)
  public String direccion;

  public BigDecimal subtotal = BigDecimal.ZERO;
  public BigDecimal envio = BigDecimal.ZERO;
  public BigDecimal total = BigDecimal.ZERO;

  @Column(length = 300)
  public String mensaje;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "venta_items", joinColumns = @JoinColumn(name = "venta_id"))
  public List<VentaLinea> items = new ArrayList<>();

  public Venta() {}
}
