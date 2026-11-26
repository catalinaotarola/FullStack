package cl.gasexpress.ventas.dto;

import jakarta.validation.constraints.*;

/** VentaItemRequest: una línea del carrito que envía React (id de producto + cantidad). Mismo formato que Productos espera. */
public record VentaItemRequest(@NotNull Long id, @Min(1) @Max(1000000) int cantidad) {}
