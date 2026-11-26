package cl.gasexpress.seguridad.dto;

/** SesionResponse: lo que recibe React al iniciar sesión: el token de acceso (JWT), su duración en segundos y el usuario. */
public record SesionResponse(String accessToken, long expiresIn, UsuarioResponse usuario) {}
