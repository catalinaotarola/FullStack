package cl.gasexpress.usuarios.client;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * SeguridadClient: el "teléfono" de Usuarios hacia Seguridad. Cuando un ADMIN cambia el rol de alguien o lo desactiva,
 * se le pide a Seguridad cerrar todas sus sesiones. Es "mejor esfuerzo": si Seguridad no responde, solo se deja un aviso
 * en el log (el JWT vence en 15 min y al renovar se vuelve a comprobar la cuenta).
 */
@Component
public class SeguridadClient {
  private static final Logger log = LoggerFactory.getLogger(SeguridadClient.class);
  private final RestClient client;
  private final String key;

  public SeguridadClient(
      @Value("${app.seguridad-url}") String url, @Value("${app.internal-key}") String key) {
    this.key = key;
    SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
    f.setConnectTimeout(Duration.ofSeconds(3));
    f.setReadTimeout(Duration.ofSeconds(5));
    this.client = RestClient.builder().baseUrl(url).requestFactory(f).build();
  }

  public void revocarSesiones(Long usuarioId) {
    try {
      client
          .delete()
          .uri("/internal/sesiones/{id}", usuarioId)
          .header("X-Internal-Key", key)
          .retrieve()
          .toBodilessEntity();
    } catch (RestClientException ex) {
      log.warn("No se pudieron revocar las sesiones del usuario {}: {}", usuarioId, ex.getMessage());
    }
  }
}
