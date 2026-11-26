package cl.gasexpress.productos.dto;

import java.math.BigDecimal;

/** ProductoResponse: lo que ve React. No incluye campos internos de la entidad (nombreClave, activo). */
public record ProductoResponse(
    Long id, String nombre, String categoria, BigDecimal precio, int stock, String imagen, boolean destacado) {}
