package cl.gasexpress.seguridad.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * RefreshSession: tabla "sesiones_refresh". Guarda el HASH (SHA-256) del token de renovación, de qué usuario
 * es y cuándo vence. Nunca se guarda el token en claro: si roban la base, no sirven los hashes.
 */
@Entity
@Table(name = "sesiones_refresh")
public class RefreshSession {
  @Id public String tokenHash;
  public Long usuarioId;
  public Instant expira;

  public RefreshSession() {}

  public RefreshSession(String hash, Long user, Instant expiry) {
    tokenHash = hash;
    usuarioId = user;
    expira = expiry;
  }
}
