package cl.gasexpress.productos.config;

import cl.gasexpress.productos.model.Producto;
import cl.gasexpress.productos.repository.ProductosRepository;
import cl.gasexpress.productos.service.ProductosService;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;

/** Seed (productos): si la tabla está vacía, carga los 6 productos iniciales de GasExpress (los mismos del frontend). */
@Configuration
public class Seed {
  @Bean
  CommandLineRunner cargarProductos(ProductosRepository repo) {
    return args -> {
      if (repo.count() > 0) return;
      Object[][] d = {
        {"Cilindro 2 Kg", "Gas", 4500, 25, "/imagenes/gas2kg.jpg", false},
        {"Cilindro 5 Kg", "Gas", 10000, 0, "/imagenes/gas5kg.jpg", false},
        {"Cilindro 15 Kg", "Gas", 20550, 24, "/imagenes/gas15kg.jpg", true},
        {"Cilindro 20 Kg", "Gas", 32000, 2, "/imagenes/gas20kg.jpg", true},
        {"Regulador Universal", "Accesorios", 12990, 40, "/imagenes/regulado.jpg", true},
        {"Manguera 1.5m", "Accesorios", 4990, 50, "/imagenes/manguera.jpg", false}
      };
      for (Object[] x : d) {
        Producto p = new Producto();
        p.nombre = (String) x[0];
        p.nombreClave = ProductosService.normalizar(p.nombre);
        p.categoria = (String) x[1];
        p.precio = BigDecimal.valueOf((Integer) x[2]);
        p.stock = (Integer) x[3];
        p.imagen = (String) x[4];
        p.destacado = (Boolean) x[5];
        repo.save(p);
      }
    };
  }
}
