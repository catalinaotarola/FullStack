package cl.gasexpress.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Application (usuarios): arranque del microservicio de USUARIOS (puerto 8082). Dueño de las cuentas y sus contraseñas (hash). */
@SpringBootApplication(scanBasePackages = "cl.gasexpress")
public class Application {
  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }
}
