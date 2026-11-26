package cl.gasexpress.usuarios.dto;

/** UsuarioResponse: lo que la API devuelve de una cuenta. Intencionalmente NO tiene passwordHash. */
public record UsuarioResponse(Long id, String usuario, String nombre, String email, String rol) {}
