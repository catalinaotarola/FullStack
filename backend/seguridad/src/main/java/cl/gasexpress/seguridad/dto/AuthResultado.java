package cl.gasexpress.seguridad.dto;

/** AuthResultado: resultado interno de login/refresh: la sesión (va en el JSON) y el token de renovación (va en cookie httpOnly). */
public record AuthResultado(SesionResponse sesion, String refresh) {}
