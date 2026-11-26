package cl.gasexpress.seguridad;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Application (seguridad): punto de arranque del microservicio de SEGURIDAD (puerto 8081).
 * Emite y renueva los JWT. scanBasePackages incluye "cl.gasexpress" para cargar también el módulo common.
 */
@SpringBootApplication(scanBasePackages = "cl.gasexpress")
public class Application {
  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }
}
