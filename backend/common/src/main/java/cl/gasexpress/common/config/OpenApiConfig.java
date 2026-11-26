package cl.gasexpress.common.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.servers.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

/**
 * OpenApiConfig: describe la API para Swagger (título, servidor = gateway y botón "Authorize" con JWT).
 * Vive en common para que los 4 servicios la reutilicen sin copiarla.
 */
@Configuration
public class OpenApiConfig {
  @Bean
  OpenAPI api(
      @Value("${spring.application.name}") String name,
      @Value("${app.gateway-url:http://localhost:8080}") String gateway) {
    return new OpenAPI()
        .info(new Info().title("GasExpress - " + name).version("1.0.0"))
        .addServersItem(new Server().url(gateway))
        .components(
            new Components()
                .addSecuritySchemes(
                    "bearerAuth",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
        .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
  }
}
