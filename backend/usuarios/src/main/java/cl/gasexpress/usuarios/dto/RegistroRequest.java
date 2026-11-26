package cl.gasexpress.usuarios.dto;

import jakarta.validation.constraints.*;

/** RegistroRequest: datos para crear una cuenta de cliente (llega desde Seguridad). Valida la contraseña igual que React. */
public record RegistroRequest(
    @NotBlank @Size(max = 100) String nombre,
    @NotBlank @Email @Size(max = 120) String email,
    @NotBlank
        @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{6,72}$",
            message = "Mínimo 6 caracteres, una mayúscula, un número y un símbolo.")
        String contrasena) {}
