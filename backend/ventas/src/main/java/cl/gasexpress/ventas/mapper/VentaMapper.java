package cl.gasexpress.ventas.mapper;

import cl.gasexpress.ventas.dto.VentaLineaResponse;
import cl.gasexpress.ventas.dto.VentaResponse;
import cl.gasexpress.ventas.model.Venta;

/** VentaMapper: convierte la entidad Venta en el DTO VentaResponse (así la API no expone la entidad ni campos internos). */
public final class VentaMapper {
  private VentaMapper() {}

  public static VentaResponse toResponse(Venta v) {
    return new VentaResponse(
        v.id,
        v.usuarioId,
        v.estado,
        v.creado,
        v.direccion,
        v.subtotal,
        v.envio,
        v.total,
        v.mensaje,
        v.items.stream().map(i -> new VentaLineaResponse(i.productoId, i.nombre, i.precio, i.cantidad)).toList());
  }
}
