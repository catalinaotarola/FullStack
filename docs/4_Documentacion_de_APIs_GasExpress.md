---
title: "Documentación de APIs — GasExpress"
lang: es
---

# 1. Cómo consultarla
- Todas las llamadas del frontend van al **Gateway**: `http://localhost:8080/api/...`
- Swagger (interactivo): **http://localhost:8080/swagger-ui.html** (selector con los 4 servicios). Cada servicio también expone su `/swagger-ui.html` en su puerto (8081–8084).
- Autenticación: cabecera `Authorization: Bearer <accessToken>` (el token se obtiene en `POST /api/auth/login`; en Swagger usa **Authorize**).
- Errores: siempre JSON `{ "timestamp", "status", "mensaje", "campos": { campo: motivo } }`.

# 2. Códigos de respuesta comunes
| Código | Significa |
|---|---|
| 200 / 201 / 204 | Correcto / creado / correcto sin contenido |
| 400 | Datos inválidos (ver `campos`) o formato incorrecto |
| 401 | Sin token, token vencido o credenciales incorrectas |
| 403 | Sin permiso (rol insuficiente, origen no permitido, venta ajena) |
| 404 | No existe |
| 409 | Conflicto (duplicado, stock insuficiente, estado no permitido) |
| 503 | Un servicio interno no responde |

# 3. Seguridad (`/api/auth`) — puerto 8081
| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/api/auth/login` | Público* | Body `{usuario, contrasena}` → `{accessToken, expiresIn, usuario}` y cookie `gx_refresh`. |
| POST | `/api/auth/registro` | Público | Body `{nombre, email, contrasena}` → 201 con el usuario (rol CLIENTE). |
| POST | `/api/auth/refresh` | Cookie* | Renueva: entrega JWT nuevo y rota la cookie. |
| POST | `/api/auth/logout` | Cookie* | Invalida la sesión (204) y borra la cookie. |
| GET | `/api/auth/me` | JWT | Perfil del usuario autenticado. |
| GET | `/api/auth/jwks` | Público | Llave pública para verificar firmas. |

\* Exigen la cabecera `X-Requested-With: GasExpress` (y `Origin` permitido si viene).

Ejemplo de login:
```
POST /api/auth/login
X-Requested-With: GasExpress
{"usuario":"admin@gasexpress.cl","contrasena":"Admin@123"}
→ 200 {"accessToken":"eyJ...","expiresIn":900,"usuario":{"id":1,"usuario":"admin","nombre":"Administrador","email":"admin@gasexpress.cl","rol":"ADMIN"}}
```
Contenido del JWT: `sub` (id), `roles`, `usuario`, `iss=gasexpress-seguridad`, `aud=gasexpress-api`, `exp` (15 min).

# 4. Usuarios (`/api/usuarios`) — puerto 8082 — solo ADMIN
| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/usuarios` | Lista cuentas activas (sin contraseñas). |
| GET | `/api/usuarios/{id}` | Una cuenta. |
| POST | `/api/usuarios` | Crea. Body `{nombre, email, contrasena, rol: ADMIN|CLIENTE}` → 201. |
| PUT | `/api/usuarios/{id}` | Edita `{nombre, email, rol}`. Si cambia el rol, se cierran sus sesiones. |
| DELETE | `/api/usuarios/{id}` | Desactiva (204). No permite la propia cuenta ni al último ADMIN (409). |

# 5. Productos (`/api/productos`) — puerto 8083
| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| GET | `/api/productos` | Público | Lista productos activos. |
| GET | `/api/productos/{id}` | Público | Un producto (404 si no existe). |
| POST | `/api/productos` | ADMIN | Crea → 201. |
| PUT | `/api/productos/{id}` | ADMIN | Edita. |
| DELETE | `/api/productos/{id}` | ADMIN | Borrado lógico (204). |

Body de creación/edición:
```
{"nombre":"Cilindro 45 Kg","categoria":"Gas","precio":50000,"stock":3,"imagen":"/imagenes/gas45.jpg","destacado":false}
```
Validaciones: nombre 3–100, categoría 3–80, precio ≥ 1, stock 0–1.000.000, imagen URL o ruta que empiece con `/`. Nombre repetido → 409.

# 6. Ventas (`/api/ventas`) — puerto 8084
| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/api/ventas` | CLIENTE/ADMIN | Crea la compra. **Cabecera obligatoria `Idempotency-Key: <UUID>`**. Body `{items:[{id,cantidad}], direccion}` → 201. |
| GET | `/api/ventas` | CLIENTE/ADMIN | Lista las propias (ADMIN: todas). |
| GET | `/api/ventas/{id}` | CLIENTE/ADMIN | Una venta (ajena → 403). |
| PUT | `/api/ventas/{id}/estado` | ADMIN | Body `{estado: ENVIADO|ENTREGADO}`; solo CONFIRMADO→ENVIADO→ENTREGADO. |

Respuesta de venta: `{id, usuarioId, estado, creado, direccion, subtotal, envio, total, mensaje, items[{productoId,nombre,precio,cantidad}]}`.

# 7. Endpoints internos (no públicos)
Solo entre microservicios, con cabecera `X-Internal-Key`; el Gateway **no** los expone.
| Servicio | Ruta | Quién la llama |
|---|---|---|
| usuarios | `POST /internal/usuarios/verificar`, `GET /internal/usuarios/{id}`, `POST /internal/usuarios` | seguridad |
| seguridad | `DELETE /internal/sesiones/{usuarioId}` | usuarios |
| productos | `POST /internal/inventario/{ventaId}` | ventas |

# 8. Rutas del Gateway
| Ruta pública | Destino |
|---|---|
| `/api/auth/**` | seguridad :8081 |
| `/api/usuarios/**` | usuarios :8082 |
| `/api/productos/**` | productos :8083 |
| `/api/ventas/**` | ventas :8084 |
| `/openapi/{servicio}` | documento OpenAPI de cada servicio (para el Swagger unificado) |
