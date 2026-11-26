package cl.gasexpress.usuarios.dto;

import jakarta.validation.constraints.*;

/** UsuarioCrearRequest: el ADMIN crea una cuenta eligiendo el rol (ADMIN o CLIENTE). */
public record UsuarioCrearRequest(
    @NotBlank @Size(max = 100) String nombre,
    @NotBlank @Email @Size(max = 120) String email,
    @NotBlank
        @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{6,72}$",
            message = "Mínimo 6 caracteres, una mayúscula, un número y un símbolo.")
        String contrasena,
    @NotBlank @Pattern(regexp = "ADMIN|CLIENTE") String rol) {}
