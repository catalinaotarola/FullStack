package cl.gasexpress.common.exception;

/**
 * ApiException: error "de negocio" con un código HTTP (404 no existe, 409 duplicado, 403 sin permiso...).
 * Los servicios la lanzan con throw; ApiErrors la convierte en una respuesta JSON.
 */
public class ApiException extends RuntimeException {
  public final int status;

  public ApiException(int status, String message) {
    super(message);
    this.status = status;
  }
}
