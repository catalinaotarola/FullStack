package cl.gasexpress.ventas;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ProductosStub: servidor HTTP FALSO que hace de microservicio Productos en las pruebas de Ventas (usa el HttpServer
 * del JDK, sin librerías extra). Responde con el status/cuerpo que el test configure y cuenta cuántas llamadas recibió.
 */
public final class ProductosStub {
  public static final HttpServer SERVER;
  public static volatile int status = 200;
  public static volatile String cuerpo = "{\"items\":[{\"id\":1,\"nombre\":\"Cilindro 15 Kg\",\"precio\":20550,\"cantidad\":2}],\"subtotal\":41100}";
  public static final AtomicInteger llamadas = new AtomicInteger();

  static {
    try {
      SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      SERVER.createContext("/internal/inventario/", ex -> {
        llamadas.incrementAndGet();
        ex.getRequestBody().readAllBytes();
        byte[] b = cuerpo.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, b.length);
        ex.getResponseBody().write(b);
        ex.close();
      });
      SERVER.start();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private ProductosStub() {}

  public static String url() {
    return "http://127.0.0.1:" + SERVER.getAddress().getPort();
  }

  public static void reiniciar() {
    status = 200;
    cuerpo = "{\"items\":[{\"id\":1,\"nombre\":\"Cilindro 15 Kg\",\"precio\":20550,\"cantidad\":2}],\"subtotal\":41100}";
    llamadas.set(0);
  }
}
