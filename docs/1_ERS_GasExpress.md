---
title: "ERS — Especificación de Requisitos de Software"
subtitle: "GasExpress (EV3: Frontend React + Backend de microservicios)"
lang: es
---

# 1. Introducción

## 1.1 Propósito
Este documento describe **qué debe hacer** el sistema GasExpress (requisitos), no cómo está programado. Sirve para que el equipo y el docente puedan verificar que lo construido cumple lo pedido.

## 1.2 Alcance
GasExpress es una tienda web de gas y accesorios. Permite ver el catálogo, registrarse, iniciar sesión, comprar (pago simulado) y, para el administrador, gestionar productos, usuarios y el estado de las ventas.

## 1.3 Definiciones
| Término | Significado |
|---|---|
| JWT | Token firmado que prueba quién eres y qué rol tienes (dura 15 min). |
| Refresh token | Token de renovación (7 días) guardado en cookie httpOnly; permite pedir un JWT nuevo. |
| Gateway | "Puerta de entrada" única del backend (puerto 8080). |
| Microservicio | Programa pequeño e independiente con una sola responsabilidad y su propia base de datos. |
| Idempotencia | Repetir la misma compra con la misma clave no la duplica ni descuenta stock dos veces. |

## 1.4 Integrantes y roles de usuario
Equipo de 2 personas (evaluación individual). Roles del sistema: **Visitante** (sin sesión), **CLIENTE** y **ADMIN**.

# 2. Descripción general

## 2.1 Arquitectura
```
 React (5173) ──► Gateway (8080) ─┬─► seguridad (8081)  login, JWT, refresh, JWKS
                                  ├─► usuarios  (8082)  cuentas y roles (BD propia)
                                  ├─► productos (8083)  catálogo e inventario (BD propia)
                                  └─► ventas    (8084)  compras y estados (BD propia)
 Llamadas internas (/internal, con X-Internal-Key): seguridad↔usuarios, ventas→productos
```
Tecnologías: React 18 + Vite + React-Bootstrap (frontend); Java 17, Spring Boot 3.5, Spring Security (OAuth2 Resource Server), Spring Cloud Gateway, JPA/Hibernate, H2 o MySQL, Springdoc/Swagger (backend).

## 2.2 Restricciones
- Una base de datos por microservicio (no se comparten tablas).
- Los endpoints `/internal/**` nunca se publican en el Gateway.
- Despliegue en la nube AWS: una instancia EC2 con Docker Compose (Caddy + React, Gateway, 4 microservicios y 4 bases MySQL). Ver Guía de despliegue.

# 3. Requisitos funcionales

| ID | Requisito | Rol | Prioridad |
|---|---|---|---|
| RF-01 | El sistema muestra el catálogo de productos (nombre, categoría, precio, stock, imagen) sin necesidad de iniciar sesión. | Todos | Alta |
| RF-02 | El usuario puede filtrar por categoría y buscar por nombre. | Todos | Media |
| RF-03 | El visitante puede registrarse con nombre, correo y contraseña (mín. 6 caracteres, una mayúscula, un número y un símbolo). El correo debe ser único. | Visitante | Alta |
| RF-04 | El usuario puede iniciar y cerrar sesión con correo/usuario y contraseña. Al iniciar recibe un JWT y una cookie de renovación. | Todos | Alta |
| RF-05 | La sesión se mantiene al recargar la página (renovación automática con la cookie). | Todos | Alta |
| RF-06 | El cliente puede agregar productos al carrito, cambiar cantidades, indicar dirección y confirmar la compra (pago simulado, envío fijo $1.400). | CLIENTE/ADMIN | Alta |
| RF-07 | Al confirmar, el stock se descuenta y la venta guarda los precios de ese momento. Reintentar la misma compra no duplica el descuento. | CLIENTE/ADMIN | Alta |
| RF-08 | El cliente ve el listado de sus compras; el ADMIN ve todas. *(Pantalla `/pedidos`; API `GET /api/ventas`.)* | CLIENTE/ADMIN | Media |
| RF-09 | El ADMIN puede crear, editar y eliminar productos (nombre único). | ADMIN | Alta |
| RF-10 | El ADMIN puede crear, editar y desactivar usuarios, sin dejar al sistema sin administrador ni desactivar su propia cuenta. *(Pantalla `/admin/usuarios`; API `/api/usuarios`.)* | ADMIN | Alta |
| RF-11 | El ADMIN puede avanzar el estado de una venta: CONFIRMADO → ENVIADO → ENTREGADO. *(Botones en `/pedidos` para el ADMIN; API `PUT /api/ventas/{id}/estado`.)* | ADMIN | Media |
| RF-12 | La página de contacto valida y envía un formulario (nombre, correo, asunto con sugerencias, mensaje). | Todos | Baja |
| RF-13 | Las rutas y opciones de administración solo aparecen/funcionan para el rol ADMIN (frontend y backend). | ADMIN | Alta |
| RF-14 | Al cambiar el rol o desactivar a un usuario, sus sesiones se cierran. | ADMIN | Media |

# 4. Requisitos no funcionales

| ID | Categoría | Requisito |
|---|---|---|
| RNF-01 | Seguridad | JWT firmado con RS256; los servicios validan la firma con la llave pública (JWKS), el issuer y la audiencia. |
| RNF-02 | Seguridad | Contraseñas guardadas con BCrypt; refresh tokens guardados como hash SHA-256 y rotados en cada uso. |
| RNF-03 | Seguridad | Cookie de renovación `httpOnly`, `SameSite=Strict`; protección CSRF con cabecera `X-Requested-With` y control de Origin. |
| RNF-04 | Seguridad | CORS restringido a los orígenes del frontend, nunca `*` con credenciales. |
| RNF-05 | Usabilidad | Interfaz responsive (Bootstrap), formularios con etiquetas, validación en vivo y autocompletado. |
| RNF-06 | Accesibilidad / HTML5 | Uso de etiquetas semánticas (header, nav, main, section, article, footer) y video embebido responsive. |
| RNF-07 | Mantenibilidad | Arquitectura por capas (controller, service, repository, dto, model) y código comentado. |
| RNF-08 | Calidad | Pruebas unitarias/integración por microservicio (JUnit 5, Mockito, MockMvc) y del frontend (Vitest). |
| RNF-09 | Documentación | API documentada con Swagger/OpenAPI, accesible desde el Gateway. |
| RNF-10 | Disponibilidad | Si un servicio interno no responde, la API devuelve un error claro (503) y la venta queda reintentable. |
| RNF-11 | Portabilidad | Configuración por variables de entorno (puertos, URLs, claves) para pasar de local a AWS sin cambiar código. |

# 5. Modelo de datos (resumen)

| Servicio | Tabla | Campos principales |
|---|---|---|
| usuarios | usuarios | id, usuario, nombre, email (único), passwordHash, rol, activo |
| seguridad | sesiones_refresh | tokenHash (PK), usuarioId, expira |
| productos | productos | id, nombre, nombreClave (único), categoria, precio, stock, imagen, destacado, activo |
| productos | salidas_inventario | ventaId (PK), huella, comprobante |
| ventas | ventas | id (UUID), usuarioId, estado, direccion, subtotal, envio, total, mensaje |
| ventas | venta_items | venta_id, productoId, nombre, precio, cantidad |

# 6. Reglas de negocio
1. Estados de venta válidos: PENDIENTE → CONFIRMADO → ENVIADO → ENTREGADO (o RECHAZADO si no hay stock).
2. Total = subtotal (precios vigentes) + envío ($1.400).
3. Un producto eliminado se marca inactivo (borrado lógico) y libera su nombre.
4. Nunca puede quedar el sistema sin un ADMIN activo.
5. Un cliente solo puede ver sus propias ventas.

# 7. Matriz de trazabilidad con la rúbrica (DSY1104)

| Indicador | Cómo se cumple | Evidencia |
|---|---|---|
| IE1.1.1 HTML5/CSS semántico, article y video | Etiquetas semánticas, `<article>` en cada producto, sección de video con iframe | `ProductoCard.jsx`, `Inicio.jsx` |
| IE1.2.1 Formularios con validación | Labels, validación, `autoComplete`, `datalist` | `Login.jsx`, `Contacto.jsx`, `ProductoModal.jsx` |
| IE1.3.1 Repositorio colaborativo | Repos públicos en GitHub con commits claros por integrante | (enlaces de entrega) |
| IE2.1.1 React + Bootstrap responsive | Componentes React-Bootstrap, Navbar y grillas | `src/components`, `src/pages` |
| IE2.3.1 Pruebas del frontend | pruebas Vitest (ver documento de cobertura) | `*.test.js(x)` |
| IE3.1.1 Backend + BD | 5 microservicios con JPA + H2/MySQL | `backend/*` |
| IE3.2.1 API REST CRUD + Swagger | CRUD de productos y usuarios, Swagger en `/swagger-ui.html` | controladores |
| IE3.3.1 Autenticación con roles y JWT | Login, JWT RS256, refresh, roles ADMIN/CLIENTE, sesión persistente, restricciones en frontend | `seguridad`, `AuthContext.jsx` |

> Nota: la rúbrica menciona Jasmine/Karma para pruebas del frontend; el proyecto usa Vitest (equivalente moderno para Vite). Se recomienda confirmarlo con el docente.
