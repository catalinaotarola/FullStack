package cl.gasexpress.ventas.dto;

import java.math.BigDecimal;

/** InventarioLineaResponse: una línea del comprobante que devuelve Productos (copia del contrato, sin compartir clases entre servicios). */
public record InventarioLineaResponse(Long id, String nombre, BigDecimal precio, int cantidad) {}
