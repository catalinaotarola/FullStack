package cl.gasexpress.usuarios.dto;

import jakarta.validation.constraints.*;

/** CredencialesRequest: lo que Seguridad pregunta (interno): ¿este usuario/correo con esta contraseña es válido? */
public record CredencialesRequest(@NotBlank @Size(max = 120) String usuario, @NotBlank @Size(max = 72) String contrasena) {}
