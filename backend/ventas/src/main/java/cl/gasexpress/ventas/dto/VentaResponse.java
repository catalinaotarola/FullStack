package cl.gasexpress.ventas.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** VentaResponse: lo que la API devuelve de una venta (estado, importes, líneas). La huella interna no se expone. */
public record VentaResponse(
    String id,
    Long usuarioId,
    String estado,
    Instant creado,
    String direccion,
    BigDecimal subtotal,
    BigDecimal envio,
    BigDecimal total,
    String mensaje,
    List<VentaLineaResponse> items) {}
