package cl.gasexpress.seguridad.repository;

import cl.gasexpress.seguridad.model.RefreshSession;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

/**
 * RefreshRepository: acceso a la tabla sesiones_refresh. "bloquear" toma un bloqueo de escritura para que
 * un mismo token de renovación no pueda usarse dos veces a la vez; deleteByUsuarioId cierra todas las sesiones de alguien.
 */
@org.springframework.stereotype.Repository
public interface RefreshRepository extends JpaRepository<RefreshSession, String> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from RefreshSession s where s.tokenHash=:hash")
  Optional<RefreshSession> bloquear(String hash);

  void deleteByUsuarioId(Long usuarioId);
}
