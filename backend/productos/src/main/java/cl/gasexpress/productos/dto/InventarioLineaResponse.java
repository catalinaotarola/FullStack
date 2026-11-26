package cl.gasexpress.productos.dto;

import java.math.BigDecimal;

/** InventarioLineaResponse: una línea del comprobante, con el nombre y el PRECIO VIGENTE al momento de la venta. */
public record InventarioLineaResponse(Long id, String nombre, BigDecimal precio, int cantidad) {}
