---
title: "Documento de Cobertura del Testing — GasExpress"
lang: es
---

# 1. Estrategia
Se prueba cada microservicio por separado (los demás se **simulan**) y el frontend sin backend real. Hay tres tipos de prueba:
- **Unitarias:** una clase aislada (p. ej. `InternalKeys`, `ApiErrors`, `JwtKeys`).
- **De servicio con base H2 en memoria:** reglas de negocio reales sin tocar datos (cada test se deshace).
- **De API (MockMvc):** peticiones HTTP con la seguridad real; los tokens se simulan con `jwt()`.

Herramientas: JUnit 5, Mockito (`@MockitoBean`), Spring Boot Test, MockMvc, Spring Security Test, un servidor HTTP falso del JDK (Productos), WebTestClient (Gateway), Vitest + Testing Library (frontend) y **JaCoCo** (cobertura backend) / **v8** (cobertura frontend).

# 2. Cómo ejecutarlas
```
cd backend
.\mvnw.cmd clean verify          # corre todas las pruebas y genera el informe JaCoCo
# informe por módulo: <modulo>\target\site\jacoco\index.html

cd frontend
npm run test:run                 # todas las pruebas
npm run test:coverage            # con cobertura (carpeta coverage/)
```

# 3. Backend — qué prueba cada archivo

## common (9 pruebas)
| Archivo | Verifica |
|---|---|
| InternalKeysTest | Acepta la clave interna correcta; rechaza incorrecta o nula (403). |
| SecuritySupportTest | El claim `roles` del JWT se convierte en `ROLE_ADMIN`; sin roles no hay permisos. |
| ApiErrorsTest | Formato de errores: negocio (código propio), duplicado 409, formato inválido 400. |

## seguridad (21 pruebas)
| Archivo | Verifica |
|---|---|
| AuthServiceTest | Login emite JWT RS256 válido (sub, roles, issuer, audiencia); credenciales malas fallan; refresh **rota** el token y el viejo deja de servir; logout y revocación cierran sesiones; hash SHA-256 estable. |
| AuthControllerTest | Login devuelve token + cookie `HttpOnly; SameSite=Strict`; exige `X-Requested-With` y Origin permitido; validación 400; refresh con cookie; `/me` exige token; `/jwks` es público y no expone la llave privada; `/internal` exige clave. |
| JwtKeysTest | Genera llaves RSA, las reutiliza al reiniciar y el JWKS no incluye la privada. |

## usuarios (20 pruebas)
| Archivo | Verifica |
|---|---|
| UsuariosServiceTest | Seed admin/cliente; correo en minúsculas y único (409); login con mensaje genérico (401); cuenta desactivada no entra; no se desactiva la propia cuenta ni al último ADMIN; cambio de rol/baja avisa a Seguridad; 404; listado sin desactivados. |
| UsuariosControllerTest | 401 sin token; 403 siendo CLIENTE; listado sin `passwordHash`; crear (201); contraseña débil (400); `/internal` solo con clave (verificar, credenciales malas 401, registrar). |

## productos (21 pruebas)
| Archivo | Verifica |
|---|---|
| ProductosServiceTest | CRUD; nombre único sin importar tildes/mayúsculas (409); borrado lógico que libera el nombre; descuento de stock y subtotal; stock insuficiente (409); **idempotencia** (mismo id no descuenta dos veces); mismo id con otro contenido (409); listas inválidas (400). |
| ProductosControllerTest | GET público; POST sin token 401, CLIENTE 403, ADMIN 201; validación 400 con detalle; 404; DELETE 204; `/internal/inventario` con y sin clave. |

## ventas (21 pruebas)
| Archivo | Verifica |
|---|---|
| VentaWorkflowTest | Compra confirmada (total = subtotal + 1.400); reintento con la misma clave no vuelve a llamar a Productos; misma clave con otro contenido 409; otra persona 403; sin stock → rechazada 409; Productos caído → 503. |
| VentaStoreTest | Venta PENDIENTE; confirmación y total; cliente solo ve lo suyo (403), ADMIN ve todo; flujo de estados válido y saltos inválidos (409); 404. |
| VentasControllerTest | 401 sin token; crear 201; falta `Idempotency-Key` 400; carrito vacío 400; listado propio; CLIENTE no cambia estado (403); ADMIN sí; estado inventado 400. |
| ProductosStub | Servidor falso que reemplaza al microservicio Productos (apoyo de las pruebas). |

## gateway (5 pruebas)
| Archivo | Verifica |
|---|---|
| GatewayRoutesTest | Existen las rutas a los 4 servicios y apuntan a 8081–8084; `/internal/**` no está publicado (404); CORS permite `localhost:5173` con credenciales y bloquea orígenes desconocidos. |

# 4. Frontend — qué prueba cada archivo (Vitest)
| Archivo | Pruebas | Verifica |
|---|---|---|
| App.test.jsx | 21 | Render y navegación de páginas, login/registro, carrito, protección de /admin por rol. |
| tiendaReducer.test.js | 20 | Reglas del carrito y productos (agregar, quitar, cantidades, stock, CARGAR_PRODUCTOS, AVISO). |
| validaciones.test.js | 12 | Reglas de validación de formularios (correo, contraseña, nombre, etc.). |
| storage.test.js | 8 | Lectura/escritura segura en localStorage y estado por defecto. |
| formatos.test.js | 4 | Formato de moneda chilena y textos. |
| api.test.js | 15 | Cliente HTTP: URL del Gateway, cabecera `X-Requested-With`, token Bearer en memoria, renovación automática ante 401, `ApiError`, productos (POST/PUT/DELETE) y venta con `Idempotency-Key`. |

# 5. Resultados y cobertura (completar al ejecutar)
> Las pruebas se escribieron y revisaron, pero el entorno donde se prepararon no podía descargar dependencias, por lo que **las cifras reales de ejecución deben registrarse en tu computador**. Ejecuta los comandos de la sección 2 y copia los valores:

| Módulo | Pruebas OK / total | Cobertura de líneas (JaCoCo) |
|---|---|---|
| common | __ / 9 | __ % |
| seguridad | __ / 21 | __ % |
| usuarios | __ / 20 | __ % |
| productos | __ / 21 | __ % |
| ventas | __ / 21 | __ % |
| gateway | __ / 5 | __ % |
| frontend (Vitest) | __ / (total que muestre Vitest) | __ % (ver `coverage/index.html`) |

# 6. Observación sobre la rúbrica
La rúbrica nombra Jasmine y Karma para el frontend. El proyecto usa **Vitest** con Testing Library, que cumple el mismo objetivo (pruebas unitarias de componentes y lógica) y es el estándar de Vite. Confirmar con el docente si acepta esta herramienta.
