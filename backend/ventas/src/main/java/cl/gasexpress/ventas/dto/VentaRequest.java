package cl.gasexpress.ventas.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

/** VentaRequest: el cuerpo de POST /api/ventas: las líneas del carrito y (opcional) la dirección de despacho. */
public record VentaRequest(
    @NotEmpty @Size(max = 50) List<@Valid VentaItemRequest> items, @Size(max = 400) String direccion) {}
