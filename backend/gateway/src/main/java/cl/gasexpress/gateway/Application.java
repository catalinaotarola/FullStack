package cl.gasexpress.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Application (gateway): arranque del API GATEWAY (puerto 8080), la única URL que conoce React. No tiene base de datos. */
@SpringBootApplication
public class Application {
  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }
}
