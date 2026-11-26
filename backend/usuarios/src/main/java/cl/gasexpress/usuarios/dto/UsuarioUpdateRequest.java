package cl.gasexpress.usuarios.dto;

import jakarta.validation.constraints.*;

/** UsuarioUpdateRequest: campos que un ADMIN puede editar de una cuenta (no incluye contraseña). */
public record UsuarioUpdateRequest(
    @NotBlank @Size(max = 100) String nombre,
    @NotBlank @Email @Size(max = 120) String email,
    @NotBlank @Pattern(regexp = "ADMIN|CLIENTE") String rol) {}
