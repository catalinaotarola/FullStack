package cl.gasexpress.seguridad.dto;

import jakarta.validation.constraints.*;

/** LoginRequest: lo que envía el formulario de login. "usuario" acepta el nombre de usuario O el correo. */
public record LoginRequest(@NotBlank @Size(max = 120) String usuario, @NotBlank @Size(max = 72) String contrasena) {}
