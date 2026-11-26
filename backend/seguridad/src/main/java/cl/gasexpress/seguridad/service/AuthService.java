package cl.gasexpress.seguridad.service;

import cl.gasexpress.common.exception.ApiException;
import cl.gasexpress.seguridad.client.UsuariosClient;
import cl.gasexpress.seguridad.dto.AuthResultado;
import cl.gasexpress.seguridad.dto.RegistroRequest;
import cl.gasexpress.seguridad.dto.SesionResponse;
import cl.gasexpress.seguridad.dto.UsuarioResponse;
import cl.gasexpress.seguridad.model.RefreshSession;
import cl.gasexpress.seguridad.repository.RefreshRepository;
import cl.gasexpress.seguridad.security.JwtKeys;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * AuthService: la lógica de seguridad. login (pide a Usuarios validar credenciales y emite JWT + refresh),
 * refresh (rota el token de renovación: el viejo se borra y se emite uno nuevo), logout y revocación
 * de todas las sesiones de un usuario. El JWT lleva sub=id, roles, usuario, issuer y audiencia "gasexpress-api".
 */
@Service
public class AuthService {
  private final UsuariosClient usuarios;
  private final RefreshRepository sessions;
  private final JwtEncoder encoder;
  private final String issuer;
  private final long seconds;

  public AuthService(
      UsuariosClient usuarios,
      RefreshRepository sessions,
      JwtKeys keys,
      @Value("${app.issuer}") String issuer,
      @Value("${app.access-seconds}") long seconds) {
    this.usuarios = usuarios;
    this.sessions = sessions;
    this.encoder = keys.encoder();
    this.issuer = issuer;
    this.seconds = seconds;
  }

  @Transactional
  public AuthResultado login(String usuario, String contrasena) {
    UsuarioResponse u = usuarios.verificar(usuario.trim(), contrasena);
    return emitir(u);
  }

  public UsuarioResponse registrar(RegistroRequest r) {
    return usuarios.crear(r);
  }

  @Transactional
  public AuthResultado refresh(String token) {
    RefreshSession s =
        sessions
            .bloquear(hash(token))
            .filter(x -> x.expira.isAfter(Instant.now()))
            .orElseThrow(() -> new ApiException(401, "La sesión expiró. Inicia sesión nuevamente."));
    UsuarioResponse u = usuarios.obtener(s.usuarioId); // si la cuenta se desactivó, falla aquí (401)
    sessions.delete(s);
    sessions.flush();
    return emitir(u);
  }

  @Transactional
  public void logout(String token) {
    if (token != null && !token.isBlank()) sessions.deleteById(hash(token));
  }

  @Transactional
  public void revocar(Long usuarioId) {
    sessions.deleteByUsuarioId(usuarioId);
  }

  public UsuarioResponse perfil(Long id) {
    return usuarios.obtener(id);
  }

  private AuthResultado emitir(UsuarioResponse u) {
    Instant now = Instant.now();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer(issuer)
            .subject(u.id().toString())
            .audience(List.of("gasexpress-api"))
            .issuedAt(now)
            .expiresAt(now.plusSeconds(seconds))
            .claim("roles", List.of(u.rol()))
            .claim("usuario", u.usuario())
            .build();
    String access =
        encoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims))
            .getTokenValue();
    byte[] bytes = new byte[48];
    new SecureRandom().nextBytes(bytes);
    String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    sessions.save(new RefreshSession(hash(refresh), u.id(), now.plus(Duration.ofDays(7))));
    return new AuthResultado(new SesionResponse(access, seconds, u), refresh);
  }

  static String hash(String value) {
    if (value == null || value.isBlank()) throw new ApiException(401, "No existe una sesión activa.");
    try {
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
