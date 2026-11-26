package cl.gasexpress.ventas.repository;

import cl.gasexpress.ventas.model.Venta;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

/** VentasRepository: lee/guarda ventas. Un cliente ve solo las suyas (findByUsuarioId...); el ADMIN ve todas. */
@org.springframework.stereotype.Repository
public interface VentasRepository extends JpaRepository<Venta, String> {
  List<Venta> findByUsuarioIdOrderByCreadoDesc(Long usuarioId);

  List<Venta> findAllByOrderByCreadoDesc();
}
