package cl.gasexpress.ventas.dto;

import java.math.BigDecimal;

/** VentaLineaResponse: línea de una venta tal como la ve React (con el precio pagado). */
public record VentaLineaResponse(Long productoId, String nombre, BigDecimal precio, int cantidad) {}
