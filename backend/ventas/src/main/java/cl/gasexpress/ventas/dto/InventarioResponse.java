package cl.gasexpress.ventas.dto;

import java.math.BigDecimal;
import java.util.List;

/** InventarioResponse: el comprobante completo de Productos (líneas + subtotal con precios vigentes). */
public record InventarioResponse(List<InventarioLineaResponse> items, BigDecimal subtotal) {}
