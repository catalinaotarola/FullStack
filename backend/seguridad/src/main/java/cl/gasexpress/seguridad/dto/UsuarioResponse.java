package cl.gasexpress.seguridad.dto;

/** UsuarioResponse: vista pública de una cuenta (sin contraseña ni hash). Es la misma forma que devuelve Usuarios. */
public record UsuarioResponse(Long id, String usuario, String nombre, String email, String rol) {}
