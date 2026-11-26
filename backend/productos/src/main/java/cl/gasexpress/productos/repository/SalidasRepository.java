package cl.gasexpress.productos.repository;

import cl.gasexpress.productos.model.SalidaInventario;
import org.springframework.data.jpa.repository.JpaRepository;

/** SalidasRepository: acceso a los comprobantes de salida de inventario (clave = id de la venta). */
@org.springframework.stereotype.Repository
public interface SalidasRepository extends JpaRepository<SalidaInventario, String> {}
