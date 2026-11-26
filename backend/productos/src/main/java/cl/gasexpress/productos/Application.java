package cl.gasexpress.productos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Application (productos): arranque del microservicio de PRODUCTOS e inventario (puerto 8083). Dueño de precios y stock. */
@SpringBootApplication(scanBasePackages = "cl.gasexpress")
public class Application {
  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }
}
