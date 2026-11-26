# Guía paso a paso: los microservicios de GasExpress

Esta guía explica cómo está armado el backend de GasExpress, cómo se conectan los servicios entre sí con tu frontend de React y cómo seguir una solicitud de principio a fin. Está pensada para que puedas **entenderlo y defenderlo**, no solo ejecutarlo.

---

## 1. La idea en una frase

Antes (EV2) todo vivía en el navegador: productos, usuarios y carrito se guardaban en `localStorage`. Ahora (EV3) React solo pinta pantallas y **pide los datos a un backend dividido en microservicios**. Cada microservicio es un programa pequeño que se encarga de **una sola cosa** y tiene **su propia base de datos**.

**Analogía: una tienda con áreas.**

| En la tienda | En GasExpress |
|---|---|
| Recepción (todos entran por ahí) | **Gateway** |
| Guardia que revisa credenciales | **Seguridad** |
| Registro de clientes y empleados | **Usuarios** |
| Bodega con precios y stock | **Productos** |
| Caja que registra cada compra | **Ventas** |

---

## 2. El mapa del sistema

```
 React (5173)
     │  una sola URL: http://localhost:8080/api
     ▼
 ┌─────────────── GATEWAY (8080) ───────────────┐   no tiene base de datos
 │  /api/auth/**      → Seguridad  (8081)       │
 │  /api/usuarios/**  → Usuarios   (8082)       │
 │  /api/productos/** → Productos  (8083)       │
 │  /api/ventas/**    → Ventas     (8084)       │
 └───────────────────────────────────────────────┘

 Conversaciones INTERNAS (el navegador no puede llegar: no pasan por el Gateway)
   Seguridad ──► Usuarios   "¿estas credenciales son válidas?"      /internal/usuarios/**
   Usuarios  ──► Seguridad  "cierra las sesiones de esta persona"    /internal/sesiones/{id}
   Ventas    ──► Productos  "descuenta este stock y dame el recibo"  /internal/inventario/{id}
   Usuarios, Productos y Ventas ──► Seguridad: bajan la llave pública (JWKS) para verificar los JWT
```

| Servicio | Puerto | Responsabilidad | Base de datos (H2 o MySQL) | Tablas |
|---|---|---|---|---|
| Gateway | 8080 | Enrutar y CORS | — | — |
| Seguridad | 8081 | Login, JWT, renovación de sesión | `gasexpress_seguridad` | `sesiones_refresh` |
| Usuarios | 8082 | Cuentas, roles, contraseñas (hash) | `gasexpress_usuarios` | `usuarios` |
| Productos | 8083 | Catálogo, precios y stock | `gasexpress_productos` | `productos`, `salidas_inventario` |
| Ventas | 8084 | Compras y su estado | `gasexpress_ventas` | `ventas`, `venta_items` |

La carpeta `common` **no es un servicio**: es código compartido (manejo de errores, validación de JWT, Swagger) que los otros módulos importan.

### ¿Por qué Seguridad y Usuarios están separados?
Porque hacen trabajos distintos:

| | **Usuarios** | **Seguridad** |
|---|---|---|
| Pregunta que responde | "¿Quién existe y qué rol tiene?" | "¿Puedes demostrar quién eres y qué puedes hacer?" |
| Guarda | Cuentas y hash de contraseñas | Llaves de firma y sesiones de renovación |
| Emite JWT | No | **Sí** (es el único con la llave privada) |
| Quién lo usa | Un ADMIN (listar, editar, desactivar) | Cualquier persona al iniciar sesión |

Ventaja: si mañana cambias la forma de iniciar sesión, no tocas la lógica de cuentas.

---

## 3. Comparativos para tener claros

**Monolito vs. microservicios**

| | Monolito (un solo programa) | Microservicios (GasExpress EV3) |
|---|---|---|
| Despliegue | Uno solo | Uno por servicio |
| Si falla una parte | Cae todo | Cae esa parte (Productos caído ≠ login caído) |
| Base de datos | Una compartida | Una por servicio |
| Dificultad | Menor | Mayor: hay que coordinar llamadas y datos repartidos |

**EV2 (React solo) vs. EV3 (React + backend)**

| | EV2 | EV3 |
|---|---|---|
| Productos | Arreglo en `localStorage` | Tabla `productos` en el servicio Productos |
| Login | Compara contraseña en el navegador | Seguridad + Usuarios, contraseña con BCrypt, JWT |
| Compra | `dispatch({type:'COMPRAR'})` descuenta local | `POST /api/ventas`, Ventas llama a Productos |
| ¿Se puede hacer trampa? | Sí (editar localStorage) | No: el servidor valida precio, stock y permisos |

**H2 vs. MySQL** (el código es el mismo, cambia solo el perfil)

| | `h2` (por defecto) | `mysql` |
|---|---|---|
| Qué es | Base en un archivo (`backend/data/`) | Servidor MySQL |
| Para qué | Laboratorio, sin instalar nada | Instalación más real |
| Cómo se elige | No hacer nada | `--spring.profiles.active=mysql` + `sql/01_crear_bases_mysql.sql` |

**Gateway vs. microservicio**

| | Gateway | Microservicio |
|---|---|---|
| Decide a quién enviar la solicitud | Sí | No |
| Revisa permisos del usuario | **No** | **Sí** (con el JWT) |
| Aplica reglas de negocio | No | Sí |

> "Una ruta existente no garantiza que el usuario tenga permiso para usarla." — por eso el Gateway enruta y cada servicio protege lo suyo.

---

## 4. Las capas dentro de un microservicio

Todos los servicios siguen la misma organización de paquetes (ejemplo en `productos`, ruta `backend/productos/src/main/java/cl/gasexpress/productos`):

| Paquete | Qué hace | Ejemplo en Productos |
|---|---|---|
| `controller` | Recibe HTTP y llama al servicio | `ProductosController` |
| `dto` | Qué datos entran y salen; valida la entrada | `ProductoRequest`, `ProductoResponse` |
| `service` | Reglas de negocio y transacciones | `ProductosService` |
| `repository` | Lee y guarda con Spring Data JPA | `ProductosRepository` |
| `model` | Entidades = tablas | `Producto`, `SalidaInventario` |
| `exception` | Convierte errores en respuestas HTTP | `GlobalExceptionHandler` |
| `config` | Seguridad y datos iniciales | `SecurityConfig`, `Seed` |

Extras: `client` (Seguridad→Usuarios, Usuarios→Seguridad), `security` (`JwtKeys` en Seguridad), `mapper` (`VentaMapper` en Ventas).

**Entidad vs. DTO:** `Producto` tiene `nombreClave` y `activo` (internos). `ProductoResponse` no los muestra. Igual con usuarios: `UsuarioResponse` **nunca** incluye `passwordHash`.

> Dentro del servicio, controller→service→repository son llamadas Java normales. El salto **HTTP** ocurre solo entre servicios distintos.

---

## 5. Recorrido 1 — Un admin crea un producto

1. En React, el admin llena el formulario (`Admin.jsx` → `guardar`). Llama a `guardarProductoApi` en `src/service/api.js`.
2. El navegador envía primero un **OPTIONS (preflight)** al Gateway porque lleva `Authorization`. El Gateway (`RoutesConfig.cors`) responde qué origen/métodos/cabeceras acepta.
3. Luego viaja el `POST http://localhost:8080/api/productos` con el JWT.
4. El Gateway ve el camino `/api/productos/**` y lo reenvía a Productos (8083) **sin cambiar la ruta**.
5. En Productos, Spring Security (`SecurityConfig`) valida el JWT con la llave pública de Seguridad y comprueba que el rol sea `ADMIN`. Si no, responde 401/403 y **el controlador ni se entera**.
6. `ProductosController.crear` recibe el JSON como `ProductoRequest`; `@Valid` revisa nombre (3–100), precio ≥ 1, imagen válida, etc. Si falla: 400 con los campos.
7. `ProductosService.guardar` normaliza el nombre ("Cilindro 5 Kg" → "cilindro 5 kg"), revisa que no exista otro igual (**si existe: 409**) y copia los datos a un `Producto`.
8. `ProductosRepository.saveAndFlush` → Hibernate arma el SQL → H2/MySQL.
9. El servicio devuelve `ProductoResponse` y el controlador responde **201 Created**.
10. React recarga el catálogo (`recargarProductos`) y la tabla se actualiza.

**Para probar el error controlado:** crea otro producto con el mismo nombre → verás 409 "Ya existe un producto con ese nombre." La clase que **detecta** el problema es `ProductosService`; la que lo **convierte en HTTP** es `GlobalExceptionHandler` (con `ApiErrors` de `common`).

---

## 6. Recorrido 2 — Iniciar sesión (Seguridad ↔ Usuarios)

1. React llama `POST /api/auth/login` con `{usuario: "admin@gasexpress.cl", contrasena: "Admin@123"}` (`AuthContext.ingresar`).
2. El Gateway lo manda a **Seguridad**.
3. `AuthController.login` revisa la cabecera `X-Requested-With: GasExpress` y que el `Origin` sea el de React (defensa contra CSRF).
4. `AuthService.login` llama a **Usuarios** por HTTP interno: `POST /internal/usuarios/verificar` con la cabecera `X-Internal-Key`.
5. Usuarios busca la cuenta (por usuario o correo), compara la contraseña con **BCrypt** y devuelve el `UsuarioResponse` (o 401).
6. Seguridad construye el **JWT**: `sub` = id, `roles` = [ADMIN], `iss` = gasexpress-seguridad, `aud` = gasexpress-api, vence en 15 min; lo **firma** con su llave privada RSA (`JwtKeys`).
7. También crea un **token de renovación** aleatorio, guarda solo su **hash** en `sesiones_refresh` y lo envía en una cookie `gx_refresh` **httpOnly** (JavaScript no puede leerla).
8. React guarda el JWT **solo en memoria** (`api.js`). Cada petición lo manda como `Authorization: Bearer …`.
9. Cuando el JWT vence, una respuesta 401 hace que `api.js` llame a `/api/auth/refresh`; Seguridad rota el token (borra el viejo, emite uno nuevo) y la petición se reintenta sola. Al recargar la página, la sesión se recupera igual con la cookie.

**¿Y los otros servicios cómo saben que el JWT es auténtico?** Bajan la **llave pública** desde `GET /api/auth/jwks`. Con ella pueden *verificar* la firma pero **no pueden fabricar** tokens.

**Conexión inversa:** si un admin cambia el rol de alguien o lo desactiva, Usuarios llama a `DELETE /internal/sesiones/{id}` en Seguridad para cerrar todas sus sesiones.

---

## 7. Recorrido 3 — Una compra (Ventas ↔ Productos)

1. En Contacto, el cliente (con sesión) confirma su pedido. React genera una **Idempotency-Key** (UUID) y envía `POST /api/ventas` con los ítems y la dirección.
2. `VentasController` obtiene el usuario **del JWT** (nunca del cuerpo) y llama a `VentaWorkflow.comprar`.
3. `VentaStore.iniciar` guarda la venta como **PENDIENTE** en la base de Ventas (id = la clave).
4. `VentaWorkflow` llama a Productos: `POST /internal/inventario/{id}` con `X-Internal-Key`. Ese endpoint **no está en el Gateway**.
5. `ProductosService.descontar`, en **una transacción local**: valida productos y stock (409 si falta), bloquea las filas, descuenta, calcula el subtotal con el **precio vigente** y guarda el comprobante en `salidas_inventario`.
6. Ventas recibe el comprobante, guarda las líneas con el **precio de compra**, suma el envío ($1.400, igual que el carrito) y deja la venta **CONFIRMADO**.
7. React recibe 201, vacía el carrito y recarga el catálogo con el stock nuevo.

**Dato clave — el precio queda congelado:** si un cilindro costaba $20.550 y sube a $25.000, la venta antigua sigue mostrando $20.550 porque `venta_items` guarda el precio pagado.

**¿Qué pasa si Productos descontó el stock pero Ventas perdió la respuesta?**
Cada base tiene su propia transacción, así que la venta puede quedar PENDIENTE. Al **reintentar con la misma clave y los mismos datos**, Productos reconoce el id en `salidas_inventario` y **devuelve el comprobante sin descontar otra vez**. Esa propiedad se llama **idempotencia**. (Si cambias el contenido, hay que usar una clave nueva; si no, 409.) En `Contacto.jsx` la clave se reutiliza solo cuando el pedido es idéntico.

Estados: `PENDIENTE → CONFIRMADO → ENVIADO → ENTREGADO` (los dos últimos los cambia un ADMIN), o `RECHAZADO`.

---

## 8. CORS en dos minutos

- Un **origen** = protocolo + host + puerto. `localhost:5173` (React) y `localhost:8080` (Gateway) son orígenes **distintos** (cambia el puerto).
- Antes de un POST con `Authorization`, el navegador pregunta con **OPTIONS** si se puede. Si no recibe permiso, **ni envía** el POST.
- Política en `RoutesConfig`: orígenes `localhost:5173` y `127.0.0.1:5173`; métodos GET/POST/PUT/DELETE/OPTIONS; cabeceras `Content-Type, Authorization, Idempotency-Key, X-Requested-With`; `allowCredentials=true` (para la cookie) y por eso el origen debe ser **concreto, nunca `*`**.
- CORS lo exige **el navegador**. Postman y las llamadas Java entre servicios no dependen de él.
- Si OPTIONS funciona pero el POST da **403**, ya no es CORS: es permiso (rol) del usuario.
- En el navegador: pestaña **Network** → mira `Origin` en la petición y `Access-Control-Allow-Origin` en la respuesta.

---

## 9. Cómo iniciar todo (paso a paso)

**Necesitas:** Java 17 o superior (`java -version`) y conexión a internet la primera vez (Maven descarga librerías). No necesitas instalar Maven: se usa `mvnw`.

**Backend** (desde la carpeta `backend`):

1. Compilar una vez: `.\mvnw.cmd -DskipTests package` (Linux/Mac: `./mvnw -DskipTests package`).
2. Iniciar los 5 servicios: `.\iniciar-servicios.ps1` (Linux/Mac: `./iniciar-servicios.sh`). Se abre una ventana por servicio. Espera ~30 segundos.
3. Comprobar: abre `http://localhost:8080/swagger-ui.html` (documentación de los 4 servicios) o `http://localhost:8081/actuator/health` (debe decir `UP`; cambia el puerto para revisar cada servicio).

**Frontend** (desde la carpeta `frontend`):

1. `npm install` (solo la primera vez).
2. `npm run dev` y abre `http://localhost:5173`.
3. Ingresa con `admin@gasexpress.cl` / `Admin@123` (admin) o `cliente@gasexpress.cl` / `Cliente@123` (cliente).

**Probar sin React (Postman o curl):**

```
# 1) Login (guarda el accessToken de la respuesta)
POST http://localhost:8080/api/auth/login
Headers: Content-Type: application/json, X-Requested-With: GasExpress
Body: {"usuario":"cliente@gasexpress.cl","contrasena":"Cliente@123"}

# 2) Ver productos (público)
GET http://localhost:8080/api/productos

# 3) Comprar (necesita Authorization y un UUID inventado)
POST http://localhost:8080/api/ventas
Headers: Authorization: Bearer <accessToken>, Idempotency-Key: 3f0c8c5e-9a43-4a6c-8c5d-1d2f3a4b5c6d
Body: {"items":[{"id":3,"cantidad":1}],"direccion":"Av. Siempre Viva 742"}
```

Repite el paso 3 con **la misma** clave: devuelve la misma venta y el stock **no baja otra vez** (idempotencia).

**Para detener:** cierra las ventanas (o `Ctrl+C` en cada una).

**Si usas MySQL:** ejecuta `backend/sql/01_crear_bases_mysql.sql`, cambia las contraseñas y arranca cada servicio con `--spring.profiles.active=mysql` y `DB_PASSWORD` definido.

---

## 10. Qué cambió en tu frontend

| Archivo | Cambio |
|---|---|
| `src/service/api.js` (nuevo) | Cliente HTTP al Gateway; JWT en memoria; renovación automática; interruptor `USAR_API` |
| `.env.development` (nuevo) | `VITE_USE_API=true` y `VITE_API_URL=http://localhost:8080/api` |
| `AuthContext.jsx` | En modo backend: login/registro/logout vía Seguridad; recupera la sesión al recargar |
| `Login.jsx` | Los envíos son `async` (esperan la respuesta del servidor) y muestran el mensaje del backend |
| `TiendaContext.jsx` + `tiendaReducer.js` | Carga el catálogo desde `/api/productos` (acciones nuevas `CARGAR_PRODUCTOS` y `AVISO`) |
| `Admin.jsx` | Crear, editar y eliminar llaman a Productos y luego recargan |
| `Contacto.jsx` | Confirmar el pedido llama a Ventas con la `Idempotency-Key` |
| `vite.config.js` | Los tests fijan `VITE_USE_API=false` para seguir probando en modo local |

**Modo local:** si borras `.env.development` (o pones `VITE_USE_API=false`), la app vuelve a funcionar solo con `localStorage`, como en la EV2. Así tus 83 pruebas siguen sirviendo.

---

## 11. Preguntas para revisar (con respuesta)

1. **¿Por qué 5173 y 8080 son orígenes distintos?** Porque el origen incluye el puerto; aunque el host sea el mismo, cambia el puerto.
2. **Si OPTIONS funciona, ¿por qué el POST aún podría dar 403?** Porque CORS ya pasó; el 403 viene de permisos: el JWT es válido pero el rol no alcanza (por ejemplo un CLIENTE creando un producto).
3. **¿En qué capa agregarías una regla para evitar nombres duplicados?** En `service` (`ProductosService.guardar`); el `controller` solo recibe y delega, y la base tiene además un índice único como red de seguridad.
4. **¿Qué datos conserva una línea de venta aunque cambie el catálogo?** El `productoId`, el nombre, el **precio pagado** y la cantidad.
5. **¿Qué pasa si Productos descuenta stock pero Ventas pierde la respuesta?** La venta queda PENDIENTE; al reintentar con la misma clave se recupera el comprobante sin descontar de nuevo (idempotencia).
6. **¿Por qué el JWT va en memoria y el refresh en cookie httpOnly?** Un script malicioso podría leer `localStorage`, pero no una cookie httpOnly; el JWT dura poco (15 min), así que si queda en memoria el riesgo es menor.
7. **¿Por qué `/internal/**` no está en el Gateway?** Para que el navegador no pueda llegar; además exige `X-Internal-Key`. Es un "pasillo" solo entre servicios.
8. **¿Por qué cada servicio tiene su propia base?** Para que sean independientes: cada uno cambia su esquema sin romper a los demás. El costo es que no hay JOIN entre bases y hay que coordinar con llamadas (y por eso existe la idempotencia).
9. **¿Qué hace que Usuarios, Productos y Ventas confíen en un JWT?** Verifican la firma con la llave pública de Seguridad, el *issuer* y la audiencia `gasexpress-api`.
10. **¿Dónde está el hash de la contraseña y por qué no se ve en la API?** En `usuarios.passwordHash`; `UsuarioResponse` no tiene ese campo.

---

## 12. Cómo explicarlo en 1 minuto (para la defensa)

> "GasExpress ahora tiene cinco servicios. React habla solo con el Gateway en el puerto 8080, que reparte según la URL. Seguridad emite el token JWT firmado; Usuarios guarda las cuentas con la contraseña encriptada; Productos maneja el catálogo y el stock; y Ventas registra las compras. Cada servicio tiene su propia base de datos y valida el token por sí mismo. Cuando alguien compra, Ventas guarda la compra como pendiente y le pide a Productos que descuente el stock por una ruta interna que el navegador no puede alcanzar. Si algo se corta, se puede reintentar con la misma clave y no se descuenta dos veces."

---

## 13. Límites y siguientes pasos (honestidad)

- **El Java no se compiló ni ejecutó donde se generó** (ese entorno no tenía acceso a Maven Central). Se partió del proyecto del profe y se revisó la sintaxis, pero la primera compilación en tu computador puede mostrar algún error menor. Si pasa, **copia el mensaje completo y mándamelo** (no lo pegues en la terminal) y lo corregimos.
- **Tests de Java:** no se incluyeron pruebas de integración de los servicios (el proyecto del profe tiene una por servicio). Es un buen siguiente paso.
- **Tus 83 pruebas de React** siguen en modo local, pero **no se volvieron a ejecutar** después de estos cambios: córrelas con `npm run test:run` y revisa que sigan en verde. No hay pruebas nuevas para el modo backend.
- La compra se confirma en **Contacto** (como ya funcionaba tu flujo). Una pantalla "Mis pedidos" que use `GET /api/ventas` queda pendiente.
- Las claves por defecto (`INTERNAL_API_KEY`, contraseñas de admin/cliente) sirven para el laboratorio; **cámbialas** si publicas esto en algún servidor.
