package cl.gasexpress.seguridad.dto;

/** CredencialesRequest: cuerpo que Seguridad envía a Usuarios (llamada interna) para comprobar usuario y contraseña. */
public record CredencialesRequest(String usuario, String contrasena) {}
