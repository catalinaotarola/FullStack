package cl.gasexpress.productos.model;

import jakarta.persistence.*;

/**
 * SalidaInventario: tabla "salidas_inventario" = el COMPROBANTE de cada venta descontada. La clave es el id de la
 * venta; "huella" resume qué productos/cantidades eran y "comprobante" guarda la respuesta en JSON. Es lo que hace
 * IDEMPOTENTE la compra: si Ventas reintenta con el mismo id, se devuelve este comprobante y NO se descuenta de nuevo.
 */
@Entity
@Table(name = "salidas_inventario")
public class SalidaInventario {
  @Id public String ventaId;

  @Column(nullable = false, length = 4096)
  public String huella;

  @Lob
  @Column(nullable = false)
  public String comprobante;

  public SalidaInventario() {}

  public SalidaInventario(String id, String hash, String receipt) {
    ventaId = id;
    huella = hash;
    comprobante = receipt;
  }
}
