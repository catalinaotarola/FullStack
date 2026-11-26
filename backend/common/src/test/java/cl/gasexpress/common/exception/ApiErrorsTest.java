package cl.gasexpress.common.exception;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;

/** ApiErrorsTest: comprueba el formato JSON de errores (status + mensaje) para errores de negocio, duplicados y mal formato. */
class ApiErrorsTest {
  private final ApiErrors errores = new ApiErrors();

  @Test
  void errorDeNegocioUsaSuCodigoYMensaje() {
    ResponseEntity<ApiErrors.ErrorBody> r = errores.domain(new ApiException(404, "No existe"));
    assertEquals(404, r.getStatusCode().value());
    assertEquals("No existe", r.getBody().mensaje());
    assertEquals(404, r.getBody().status());
  }

  @Test
  void duplicadoDa409() {
    ResponseEntity<ApiErrors.ErrorBody> r = errores.duplicate(new DataIntegrityViolationException("x"));
    assertEquals(409, r.getStatusCode().value());
  }

  @Test
  void formatoInvalidoDa400() {
    ResponseEntity<ApiErrors.ErrorBody> r = errores.bad(new IllegalArgumentException("x"));
    assertEquals(400, r.getStatusCode().value());
    assertTrue(r.getBody().campos().isEmpty());
  }

  @Test
  void apiExceptionGuardaStatus() {
    assertEquals(409, new ApiException(409, "m").status);
  }
}
