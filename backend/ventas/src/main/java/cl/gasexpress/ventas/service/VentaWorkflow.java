package cl.gasexpress.ventas.service;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.ventas.dto.InventarioResponse;
import cl.gasexpress.ventas.dto.VentaRequest;
import cl.gasexpress.ventas.model.Venta;
import java.time.Duration;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;

/**
 * VentaWorkflow: orquesta la compra entre DOS microservicios. 1) Ventas guarda la venta PENDIENTE; 2) llama por HTTP interno
 * a Productos (/internal/inventario/{id}, con X-Internal-Key) para validar precios/stock y descontar; 3) con el comprobante
 * confirma la venta. Cada servicio tiene su propia transacción, por eso la clave de idempotencia permite reintentar sin
 * descontar dos veces. No tiene @Transactional a propósito: no se mantiene una transacción abierta durante una llamada HTTP.
 */
@Service
public class VentaWorkflow {
  private final VentaStore store;
  private final RestClient client;
  private final String key;

  public VentaWorkflow(
      VentaStore s, @Value("${app.productos-url}") String url, @Value("${app.internal-key}") String key) {
    store = s;
    this.key = key;
    SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
    f.setConnectTimeout(Duration.ofSeconds(3));
    f.setReadTimeout(Duration.ofSeconds(5));
    client = RestClient.builder().baseUrl(url).requestFactory(f).build();
  }

  public synchronized Venta comprar(String id, Long user, VentaRequest form) {
    Venta v = store.iniciar(id, user, form);
    if (!v.estado.equals("PENDIENTE")) return v; // reintento de una venta ya resuelta: se devuelve tal cual
    try {
      InventarioResponse receipt =
          client
              .post()
              .uri("/internal/inventario/{id}", id)
              .header("X-Internal-Key", key)
              .body(form.items())
              .retrieve()
              .body(InventarioResponse.class);
      return store.confirmar(id, Objects.requireNonNull(receipt));
    } catch (HttpClientErrorException ex) {
      if (ex.getStatusCode().value() == 403)
        throw new ApiException(503, "No se pudo comunicar con inventario. Reintenta con la misma clave.");
      String reason = "No fue posible confirmar productos o stock. Revisa el catálogo.";
      store.rechazar(id, reason);
      throw new ApiException(409, reason);
    } catch (RestClientException ex) {
      throw new ApiException(503, "Inventario no responde. La venta sigue pendiente; reintenta sin cambiar la clave.");
    }
  }
}
