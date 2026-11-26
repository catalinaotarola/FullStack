package cl.gasexpress.productos.dto;

/** InventarioItemRequest: una línea que Ventas pide descontar (id de producto + cantidad). Solo uso interno. */
public record InventarioItemRequest(Long id, int cantidad) {}
