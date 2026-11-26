package cl.gasexpress.seguridad.client;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.seguridad.dto.CredencialesRequest;
import cl.gasexpress.seguridad.dto.RegistroRequest;
import cl.gasexpress.seguridad.dto.UsuarioResponse;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;

/**
 * UsuariosClient: el "teléfono" de Seguridad hacia Usuarios. Seguridad NO guarda cuentas ni contraseñas;
 * le pregunta a Usuarios por HTTP interno (/internal/**, con X-Internal-Key) si las credenciales son correctas,
 * si una cuenta sigue activa y para crear cuentas nuevas. Traduce los errores de Usuarios a ApiException.
 */
@Component
public class UsuariosClient {
  private final RestClient client;
  private final String key;

  public UsuariosClient(
      @Value("${app.usuarios-url}") String url, @Value("${app.internal-key}") String key) {
    this.key = key;
    SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
    f.setConnectTimeout(Duration.ofSeconds(3));
    f.setReadTimeout(Duration.ofSeconds(5));
    this.client = RestClient.builder().baseUrl(url).requestFactory(f).build();
  }

  public UsuarioResponse verificar(String usuario, String contrasena) {
    try {
      return client
          .post()
          .uri("/internal/usuarios/verificar")
          .header("X-Internal-Key", key)
          .body(new CredencialesRequest(usuario, contrasena))
          .retrieve()
          .body(UsuarioResponse.class);
    } catch (RestClientResponseException ex) {
      throw traducir(ex, "Usuario o contraseña incorrectos.");
    } catch (RestClientException ex) {
      throw sinConexion();
    }
  }

  public UsuarioResponse obtener(Long id) {
    try {
      return client
          .get()
          .uri("/internal/usuarios/{id}", id)
          .header("X-Internal-Key", key)
          .retrieve()
          .body(UsuarioResponse.class);
    } catch (RestClientResponseException ex) {
      throw new ApiException(401, "La cuenta no está activa.");
    } catch (RestClientException ex) {
      throw sinConexion();
    }
  }

  public UsuarioResponse crear(RegistroRequest r) {
    try {
      return client
          .post()
          .uri("/internal/usuarios")
          .header("X-Internal-Key", key)
          .body(r)
          .retrieve()
          .body(UsuarioResponse.class);
    } catch (RestClientResponseException ex) {
      throw traducir(ex, "No se pudo crear la cuenta.");
    } catch (RestClientException ex) {
      throw sinConexion();
    }
  }

  private ApiException traducir(RestClientResponseException ex, String porDefecto) {
    String mensaje = porDefecto;
    try {
      Map<?, ?> cuerpo = ex.getResponseBodyAs(Map.class);
      if (cuerpo != null && cuerpo.get("mensaje") != null) mensaje = cuerpo.get("mensaje").toString();
    } catch (Exception ignorado) {
      // si el cuerpo no es JSON se usa el mensaje por defecto
    }
    int estado = ex.getStatusCode().value();
    if (estado == 403 || estado >= 500) return new ApiException(503, "El servicio de usuarios no está disponible.");
    return new ApiException(estado, mensaje);
  }

  private ApiException sinConexion() {
    return new ApiException(503, "El servicio de usuarios no responde. Intenta nuevamente.");
  }
}
