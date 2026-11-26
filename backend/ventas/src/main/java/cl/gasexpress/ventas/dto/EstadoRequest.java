package cl.gasexpress.ventas.dto;

import jakarta.validation.constraints.*;

/** EstadoRequest: cambio de estado que hace un ADMIN (CONFIRMADO -> ENVIADO -> ENTREGADO). */
public record EstadoRequest(@NotBlank @Pattern(regexp = "ENVIADO|ENTREGADO") String estado) {}
