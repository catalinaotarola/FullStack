package cl.gasexpress.productos.service;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.productos.dto.*;
import cl.gasexpress.productos.model.Producto;
import cl.gasexpress.productos.model.SalidaInventario;
import cl.gasexpress.productos.repository.ProductosRepository;
import cl.gasexpress.productos.repository.SalidasRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * ProductosService: reglas de negocio del catálogo. CRUD con nombre único (409 si se repite) y la operación clave
 * "descontar": valida productos y stock, bloquea filas, descuenta, calcula el subtotal con el precio vigente y guarda
 * el comprobante en una sola transacción local. Si la misma venta llega otra vez, devuelve el comprobante (idempotencia).
 */
@Service
public class ProductosService {
  private final ProductosRepository products;
  private final SalidasRepository salidas;
  private final ObjectMapper json;

  public ProductosService(ProductosRepository p, SalidasRepository s, ObjectMapper j) {
    products = p;
    salidas = s;
    json = j;
  }

  public static ProductoResponse vista(Producto p) {
    return new ProductoResponse(p.id, p.nombre, p.categoria, p.precio, p.stock, p.imagen, p.destacado);
  }

  public static String normalizar(String s) {
    return Normalizer.normalize(s.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
  }

  public List<ProductoResponse> listar() {
    return products.findByActivoTrueOrderByIdAsc().stream().map(ProductosService::vista).toList();
  }

  public ProductoResponse obtener(Long id) {
    return vista(products.findById(id).filter(p -> p.activo).orElseThrow(() -> new ApiException(404, "Producto no encontrado.")));
  }

  @Transactional
  public ProductoResponse guardar(Long id, ProductoRequest f) {
    String key = normalizar(f.nombre());
    if (products.existsByNombreClaveAndActivoTrueAndIdNot(key, id == null ? -1L : id))
      throw new ApiException(409, "Ya existe un producto con ese nombre.");
    Producto p =
        id == null
            ? new Producto()
            : products.bloquear(id).filter(x -> x.activo).orElseThrow(() -> new ApiException(404, "Producto no encontrado."));
    p.nombre = f.nombre().trim();
    p.nombreClave = key;
    p.categoria = f.categoria().trim();
    p.precio = f.precio();
    p.stock = f.stock();
    p.imagen = f.imagen().trim();
    p.destacado = Boolean.TRUE.equals(f.destacado());
    return vista(products.saveAndFlush(p));
  }

  @Transactional
  public void eliminar(Long id) {
    Producto p = products.bloquear(id).filter(x -> x.activo).orElseThrow(() -> new ApiException(404, "Producto no encontrado."));
    p.activo = false;
    p.nombreClave = p.nombreClave + "#eliminado-" + p.id; // libera el nombre para poder reutilizarlo
    products.save(p);
  }

  @Transactional
  public InventarioResponse descontar(String ventaId, List<InventarioItemRequest> items) {
    if (items == null
        || items.isEmpty()
        || items.size() > 50
        || items.stream().anyMatch(i -> i.id() == null || i.cantidad() < 1)
        || items.stream().map(InventarioItemRequest::id).distinct().count() != items.size())
      throw new ApiException(400, "La compra requiere productos únicos y cantidades enteras positivas.");
    List<InventarioItemRequest> ordered = items.stream().sorted(Comparator.comparing(InventarioItemRequest::id)).toList();
    String fingerprint = ordered.toString();
    Optional<SalidaInventario> existing = salidas.findById(ventaId);
    if (existing.isPresent()) {
      if (!existing.get().huella.equals(fingerprint))
        throw new ApiException(409, "La venta ya fue utilizada con otros productos.");
      return leer(existing.get().comprobante); // reintento: mismo comprobante, sin descontar otra vez
    }
    List<InventarioLineaResponse> lines = new ArrayList<>();
    BigDecimal subtotal = BigDecimal.ZERO;
    for (InventarioItemRequest i : ordered) { // orden por id = evita bloqueos cruzados
      Producto p = products.bloquear(i.id()).filter(x -> x.activo).orElseThrow(() -> new ApiException(409, "Un producto ya no está disponible."));
      if (p.stock < i.cantidad()) throw new ApiException(409, "Stock insuficiente de " + p.nombre + ".");
      p.stock -= i.cantidad();
      lines.add(new InventarioLineaResponse(p.id, p.nombre, p.precio, i.cantidad()));
      subtotal = subtotal.add(p.precio.multiply(BigDecimal.valueOf(i.cantidad())));
    }
    InventarioResponse receipt = new InventarioResponse(lines, subtotal);
    salidas.saveAndFlush(new SalidaInventario(ventaId, fingerprint, escribir(receipt)));
    return receipt;
  }

  private String escribir(InventarioResponse c) {
    try {
      return json.writeValueAsString(c);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private InventarioResponse leer(String c) {
    try {
      return json.readValue(c, InventarioResponse.class);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
