package cl.gasexpress.ventas.service;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.ventas.dto.InventarioResponse;
import cl.gasexpress.ventas.dto.VentaRequest;
import cl.gasexpress.ventas.model.Venta;
import cl.gasexpress.ventas.model.VentaLinea;
import cl.gasexpress.ventas.repository.VentasRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * VentaStore: la parte "base de datos" de Ventas, con transacciones cortas. iniciar (crea la venta PENDIENTE o recupera
 * la existente si es un reintento), confirmar (guarda líneas, calcula envío y total), rechazar, listar/obtener (con
 * control de dueño) y cambiar de estado. Solo toca la base de Ventas.
 */
@Service
public class VentaStore {
  private final VentasRepository repo;
  private final BigDecimal envio;

  public VentaStore(VentasRepository r, @Value("${app.envio:1400}") long envio) {
    repo = r;
    this.envio = BigDecimal.valueOf(envio);
  }

  @Transactional
  public Venta iniciar(String id, Long user, VentaRequest form) {
    String hash = hash(form.toString());
    Optional<Venta> old = repo.findById(id);
    if (old.isPresent()) {
      Venta v = old.get();
      if (!v.usuarioId.equals(user)) throw new ApiException(403, "Esa venta pertenece a otro usuario.");
      if (!v.huella.equals(hash)) throw new ApiException(409, "Utiliza una clave nueva si cambias el contenido de la compra.");
      return v;
    }
    Venta v = new Venta();
    v.id = id;
    v.usuarioId = user;
    v.huella = hash;
    v.direccion = form.direccion() == null || form.direccion().isBlank() ? null : form.direccion().trim();
    return repo.saveAndFlush(v);
  }

  @Transactional
  public Venta confirmar(String id, InventarioResponse receipt) {
    Venta v = repo.findById(id).orElseThrow();
    if (!v.estado.equals("PENDIENTE")) return v;
    v.items =
        receipt.items().stream()
            .map(i -> new VentaLinea(i.id(), i.nombre(), i.precio(), i.cantidad()))
            .collect(Collectors.toCollection(ArrayList::new));
    v.subtotal = receipt.subtotal();
    v.envio = envio;
    v.total = v.subtotal.add(v.envio);
    v.estado = "CONFIRMADO";
    v.mensaje = "Compra confirmada. Pago simulado.";
    return repo.saveAndFlush(v);
  }

  @Transactional
  public Venta rechazar(String id, String message) {
    Venta v = repo.findById(id).orElseThrow();
    v.estado = "RECHAZADO";
    v.mensaje = message;
    return repo.saveAndFlush(v);
  }

  public List<Venta> listar(Jwt jwt) {
    return admin(jwt) ? repo.findAllByOrderByCreadoDesc() : repo.findByUsuarioIdOrderByCreadoDesc(Long.valueOf(jwt.getSubject()));
  }

  public Venta obtener(String id, Jwt jwt) {
    Venta v = repo.findById(id).orElseThrow(() -> new ApiException(404, "Venta no encontrada."));
    if (!admin(jwt) && !v.usuarioId.toString().equals(jwt.getSubject()))
      throw new ApiException(403, "No tienes acceso a esa venta.");
    return v;
  }

  @Transactional
  public Venta estado(String id, String state) {
    Venta v = repo.findById(id).orElseThrow(() -> new ApiException(404, "Venta no encontrada."));
    boolean valido =
        (v.estado.equals("CONFIRMADO") && state.equals("ENVIADO")) || (v.estado.equals("ENVIADO") && state.equals("ENTREGADO"));
    if (!valido) throw new ApiException(409, "Transición de estado no permitida.");
    v.estado = state;
    return repo.save(v);
  }

  private boolean admin(Jwt jwt) {
    List<String> roles = jwt.getClaimAsStringList("roles");
    return roles != null && roles.contains("ADMIN");
  }

  private String hash(String text) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
