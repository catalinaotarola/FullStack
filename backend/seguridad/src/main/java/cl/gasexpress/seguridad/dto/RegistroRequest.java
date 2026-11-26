package cl.gasexpress.seguridad.dto;

import jakarta.validation.constraints.*;

/**
 * RegistroRequest: datos para crear una cuenta de cliente. La contraseña debe cumplir la misma regla que el
 * formulario de React: 6+ caracteres, una mayúscula, un número y un símbolo.
 */
public record RegistroRequest(
    @NotBlank @Size(max = 100) String nombre,
    @NotBlank @Email @Size(max = 120) String email,
    @NotBlank
        @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{6,72}$",
            message = "Mínimo 6 caracteres, una mayúscula, un número y un símbolo.")
        String contrasena) {}
