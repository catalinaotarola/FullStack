package cl.gasexpress.productos.dto;

import java.math.BigDecimal;
import java.util.List;

/** InventarioResponse: comprobante completo que Productos devuelve a Ventas: las líneas y el subtotal calculado aquí. */
public record InventarioResponse(List<InventarioLineaResponse> items, BigDecimal subtotal) {}
