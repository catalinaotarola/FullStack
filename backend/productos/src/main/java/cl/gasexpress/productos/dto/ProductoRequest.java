package cl.gasexpress.productos.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * ProductoRequest: JSON que envía el formulario de admin para crear/editar. Las anotaciones validan la entrada
 * ANTES de llegar al servicio (@Valid en el controlador). La imagen puede ser URL (https://...) o ruta del sitio (/imagenes/x.jpg).
 */
public record ProductoRequest(
    @NotBlank @Size(min = 3, max = 100) String nombre,
    @NotBlank @Size(min = 3, max = 80) String categoria,
    @NotNull @DecimalMin("1") @Digits(integer = 10, fraction = 0) BigDecimal precio,
    @NotNull @Min(0) @Max(1000000) Integer stock,
    @NotBlank @Size(max = 2048) @Pattern(regexp = "(https?://|/)[^\\s]+") String imagen,
    Boolean destacado) {}
