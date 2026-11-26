---
title: "Documento de APIs e Integración — GasExpress"
lang: es
---

# 1. Visión general
El frontend React habla con **un solo punto**: el Gateway. El Gateway reenvía según la ruta. Los microservicios se hablan entre sí por HTTP interno protegido con una clave compartida.

```
Navegador (React :5173)
      │  HTTPS/HTTP + JWT (Bearer) + cookie gx_refresh
      ▼
Gateway :8080 ──► seguridad :8081 ◄──────► usuarios :8082
              ├─► productos :8083 ◄── ventas :8084
              └─► ventas    :8084
```

# 2. Integración frontend ↔ backend
| Tema | Cómo se integra | Archivo |
|---|---|---|
| URL base | `VITE_API_URL` (por defecto `http://localhost:8080/api`) | `frontend/.env.development`, `src/service/api.js` |
| Modo | `VITE_USE_API=true` usa backend; `false` usa localStorage (los tests usan `false`) | `api.js`, `vite.config.js` |
| Token de acceso | JWT en memoria (no en localStorage) y cabecera `Authorization: Bearer` | `api.js` |
| Renovación | Ante un 401 llama `POST /auth/refresh` (cookie httpOnly) y reintenta una vez | `api.js` |
| Sesión al recargar | `AuthContext` pide un refresh al iniciar; si hay cookie válida restaura la sesión. Mientras tanto expone `cargando=true` y las rutas protegidas esperan (muestran «Cargando…») en vez de redirigir antes de tiempo | `AuthContext.jsx`, `RutaAdmin.jsx`, `RutaSesion.jsx` |
| Roles en pantalla | `esAdmin` oculta el menú Admin y protege `/admin`: sin sesión → `/login`; cliente con sesión → Inicio. El backend vuelve a verificar el rol (403) | `Header.jsx`, `RutaAdmin.jsx`, `RutaSesion.jsx` |
| Compras | `Idempotency-Key` (UUID) por compra; reintentar no duplica | `Contacto.jsx` (formulario de pedido), `api.js` |
| Errores | `ApiError` con `mensaje` y `campos` del backend se muestran en los formularios | `api.js` |

# 3. Integración entre microservicios
| Flujo | Pasos |
|---|---|
| **Login** | React → Gateway → seguridad; seguridad pregunta a usuarios (`/internal/usuarios/verificar`), firma el JWT (RS256) y guarda el hash del refresh token. |
| **Verificar JWT** | usuarios, productos y ventas descargan la llave pública (`/api/auth/jwks`) y validan firma, issuer y audiencia. No consultan a seguridad en cada petición. |
| **Compra** | ventas guarda la venta PENDIENTE → llama a productos (`/internal/inventario/{id}`) que valida stock, descuenta y devuelve comprobante → ventas confirma (total = subtotal + envío). |
| **Reintento** | Misma `Idempotency-Key`: ventas devuelve la venta; productos devuelve el comprobante guardado sin descontar otra vez. |
| **Cambio de rol / baja** | usuarios avisa a seguridad (`DELETE /internal/sesiones/{id}`) para cerrar sesiones. |

# 4. Configuración por variables de entorno
| Variable | Usada por | Local | En AWS |
|---|---|---|---|
| `INTERNAL_API_KEY` | todos | clave de ejemplo | **cambiar** por una secreta de 32+ caracteres |
| `AUTH_JWKS_URL` | usuarios, productos, ventas | `http://localhost:8081/api/auth/jwks` | URL interna de seguridad |
| `SEGURIDAD_URL`, `USUARIOS_URL`, `PRODUCTOS_URL`, `VENTAS_URL` | gateway y servicios | localhost:808x | direcciones internas (DNS/ALB/Service) |
| `FRONTEND_ORIGINS` | gateway, seguridad | `http://localhost:5173` | dominio real del frontend |
| `COOKIE_SECURE` | seguridad | `false` | `true` si hay HTTPS |
| `SPRING_PROFILES_ACTIVE` | todos | `h2` | `mysql` |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | cada servicio | (H2 en archivo) | cadena de RDS MySQL |
| `ADMIN_PASSWORD`, `CLIENTE_PASSWORD` | usuarios | `Admin@123`, `Cliente@123` | **cambiar** |
| `VITE_API_URL`, `VITE_USE_API`, `VITE_VIDEO_URL` | frontend (al compilar) | `.env.development` | URL pública del Gateway |

# 5. Despliegue en AWS (implementado)
Todo corre en **una instancia EC2 (Ubuntu 24.04, t3.large)** con Docker Compose, igual que el laboratorio del curso:

| Contenedor | Función | Puerto |
|---|---|---|
| web (Caddy) | Sirve el frontend React compilado y reenvía `/api` y Swagger al Gateway. Único con puertos públicos (80/443). | 80/443 |
| gateway | Entrada del backend | 8080 interno |
| seguridad, usuarios, productos, ventas | Microservicios | 8081–8084 internos |
| db-seguridad, db-usuarios, db-productos, db-ventas | Una base MySQL 8.4 por servicio, con volumen propio | 3306 interno |

Decisiones clave:
1. **Mismo dominio para React y API:** Caddy sirve ambos bajo la misma dirección, así la cookie `SameSite=Strict` de renovación funciona y no hay problemas de CORS. React se compila con `VITE_API_URL=/api`.
2. **Seguridad de red:** el grupo de seguridad solo abre 22 (tu IP), 80 y 443. Los microservicios y MySQL no tienen puertos públicos.
3. **Secretos:** `configurar.sh` genera contraseñas aleatorias en `.env` (no se sube a Git), incluida la clave interna entre servicios.
4. **Persistencia:** volúmenes para cada MySQL y para las llaves RSA del JWT (los tokens siguen válidos tras reiniciar).
5. **HTTPS:** opcional con un dominio (por ejemplo `IP-con-guiones.sslip.io`); Caddy obtiene el certificado automáticamente y se activa `COOKIE_SECURE=true`.

El paso a paso está en la **Guía de despliegue en AWS**.

# 6. Cómo probar la integración
1. Levantar los 5 servicios y el frontend (ver Manual de Usuario).
2. En Swagger (8080) ejecutar `POST /api/auth/login`, copiar el token y pulsar *Authorize*.
3. Probar `GET /api/productos`, crear un producto (ADMIN) y una compra (`POST /api/ventas` con `Idempotency-Key`); repetir la compra con la misma clave y comprobar que el stock baja una sola vez.
4. En el navegador: iniciar sesión, comprar, recargar la página (la sesión se mantiene) y entrar a `/admin` con cliente (debe volver al Inicio), sin sesión (debe ir a Ingresar) y con admin.
