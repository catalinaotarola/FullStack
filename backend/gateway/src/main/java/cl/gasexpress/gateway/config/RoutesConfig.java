package cl.gasexpress.gateway.config;

import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.*;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.*;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

/**
 * RoutesConfig: el "recepcionista" del sistema. Hace dos cosas:
 * 1) ENRUTAR: según el camino de la URL elige el microservicio (la ruta se conserva tal cual).
 *      /api/auth/**      -> seguridad  (8081)
 *      /api/usuarios/**  -> usuarios   (8082)
 *      /api/productos/** -> productos  (8083)
 *      /api/ventas/**    -> ventas     (8084)
 *    Las rutas /internal/** NO están aquí: el navegador nunca puede llegar a ellas.
 * 2) CORS: dice al navegador qué origen (React en :5173) puede llamar, con qué métodos y cabeceras, y permite cookies
 *    (credenciales) con origen concreto, nunca "*".
 * El Gateway NO valida permisos: eso lo hace cada microservicio con el JWT.
 */
@Configuration
public class RoutesConfig {
  @Bean
  RouteLocator routes(
      RouteLocatorBuilder b,
      @Value("${app.seguridad-url}") String seguridad,
      @Value("${app.usuarios-url}") String usuarios,
      @Value("${app.productos-url}") String productos,
      @Value("${app.ventas-url}") String ventas) {
    return b.routes()
        .route("seguridad", r -> r.path("/api/auth/**").uri(seguridad))
        .route("usuarios", r -> r.path("/api/usuarios/**").uri(usuarios))
        .route("productos", r -> r.path("/api/productos/**").uri(productos))
        .route("ventas", r -> r.path("/api/ventas/**").uri(ventas))
        .route("docs-seguridad", r -> r.path("/openapi/seguridad").filters(f -> f.setPath("/v3/api-docs")).uri(seguridad))
        .route("docs-usuarios", r -> r.path("/openapi/usuarios").filters(f -> f.setPath("/v3/api-docs")).uri(usuarios))
        .route("docs-productos", r -> r.path("/openapi/productos").filters(f -> f.setPath("/v3/api-docs")).uri(productos))
        .route("docs-ventas", r -> r.path("/openapi/ventas").filters(f -> f.setPath("/v3/api-docs")).uri(ventas))
        .build();
  }

  @Bean
  CorsWebFilter cors(@Value("${app.allowed-origins}") String origins) {
    CorsConfiguration c = new CorsConfiguration();
    c.setAllowedOrigins(Arrays.asList(origins.split(",")));
    c.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    c.setAllowedHeaders(List.of("Content-Type", "Authorization", "Idempotency-Key", "X-Requested-With"));
    c.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", c);
    return new CorsWebFilter(source);
  }
}
