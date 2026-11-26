package cl.gasexpress.ventas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Application (ventas): arranque del microservicio de VENTAS (puerto 8084). Registra las compras y coordina con Productos. */
@SpringBootApplication(scanBasePackages = "cl.gasexpress")
public class Application {
  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }
}
