package cl.gasexpress.gateway;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * GatewayRoutesTest: prueba el Gateway (puerto 8080). Verifica que existen las rutas hacia los 4 microservicios con los
 * puertos correctos, que /internal/** NO está publicada (404), y que CORS permite al frontend (localhost:5173) con cookies
 * y bloquea orígenes desconocidos. No necesita que los otros servicios estén encendidos.
 */
@SpringBootTest
@AutoConfigureWebTestClient
class GatewayRoutesTest {
  @Autowired RouteLocator locator;
  @Autowired WebTestClient web;

  @Test
  void existenLasRutasHaciaLosCuatroServicios() {
    List<Route> rutas = locator.getRoutes().collectList().block();
    assertNotNull(rutas);
    for (String id : List.of("seguridad", "usuarios", "productos", "ventas")) {
      assertTrue(rutas.stream().anyMatch(r -> r.getId().equals(id)), "Falta la ruta " + id);
    }
  }

  @Test
  void cadaRutaApuntaASuPuerto() {
    List<Route> rutas = locator.getRoutes().collectList().block();
    assertNotNull(rutas);
    assertEquals(8081, uri(rutas, "seguridad"));
    assertEquals(8082, uri(rutas, "usuarios"));
    assertEquals(8083, uri(rutas, "productos"));
    assertEquals(8084, uri(rutas, "ventas"));
  }

  private int uri(List<Route> rutas, String id) {
    return rutas.stream().filter(r -> r.getId().equals(id)).findFirst().orElseThrow().getUri().getPort();
  }

  @Test
  void internalNoEstaPublicadoEnElGateway() {
    web.get().uri("/internal/inventario/1").exchange().expectStatus().isNotFound();
  }

  @Test
  void corsPermiteAlFrontendConCredenciales() {
    web.options().uri("/api/productos")
        .header("Origin", "http://localhost:5173")
        .header("Access-Control-Request-Method", "GET")
        .exchange()
        .expectStatus().isOk()
        .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:5173")
        .expectHeader().valueEquals("Access-Control-Allow-Credentials", "true");
  }

  @Test
  void corsBloqueaOrigenesDesconocidos() {
    web.options().uri("/api/productos")
        .header("Origin", "http://sitio-malo.com")
        .header("Access-Control-Request-Method", "GET")
        .exchange()
        .expectHeader().doesNotExist("Access-Control-Allow-Origin");
  }
}
