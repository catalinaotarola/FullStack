---
title: "Guía de despliegue en AWS y cumplimiento de la pauta — GasExpress EV3"
lang: es
---

# 0. Resumen: qué vas a lograr
Al terminar, **todo GasExpress funciona en la nube, sin nada local**: abres una dirección en el navegador y tienes la tienda (React) conectada al backend de microservicios con base de datos MySQL, todo dentro de **una sola instancia EC2** con Docker. Tu computador solo se usa para subir el código a GitHub y conectarte por SSH.

```
Navegador ──► EC2 (Ubuntu + Docker)
               ├─ web (Caddy): React compilado + proxy /api  ← única puerta pública (80/443)
               ├─ gateway :8080 ─► seguridad :8081 · usuarios :8082 · productos :8083 · ventas :8084
               └─ 4 bases MySQL (una por servicio, con su volumen)
```

**Por qué esta guía y no la de "Amazon Linux + nohup java -jar":** esa guía sirve para UN jar en una t2.micro (1 GB). GasExpress son 5 programas Java y 4 bases MySQL: necesitan ~4–5 GB de RAM. Por eso se usa la guía de Docker del profesor (GameTech), adaptada a GasExpress. Los archivos ya están listos en `backend/`: `Dockerfile`, `compose.yaml`, `Caddyfile`, `configurar.sh`, `desplegar.sh`, `instalar-docker-ubuntu.sh`.

> **Sinceridad técnica:** estos archivos se escribieron siguiendo la guía del curso y se revisaron la sintaxis y la lógica, pero **no pude ejecutarlos** (mi entorno no tiene Docker ni acceso a las dependencias). Es normal que el primer despliegue necesite algún ajuste; si algo falla, copia el mensaje (no contraseñas) y lo corregimos. La sección 9 tiene una tabla de diagnóstico.

# 1. Antes de empezar (checklist)
- [ ] Cuenta AWS del laboratorio (AWS Academy) iniciada, con saldo y la región indicada por el curso.
- [ ] Revisar en la consola qué **tipos de instancia** permite el laboratorio (idealmente `t3.large`, 8 GiB). Si solo permite 4 GiB (`t3.medium`), avísame: hay que ajustar memoria.
- [ ] El proyecto en GitHub (sección 2).
- [ ] Un cliente SSH (PowerShell de Windows ya trae `ssh`) y el archivo de llave `.pem` del laboratorio.

# 2. Dejar el código listo en GitHub (la pauta lo exige)
La pauta pide **dos enlaces públicos: frontend y backend**, con commits claros y tareas repartidas entre las dos integrantes.

1. Crea dos repositorios **públicos**: `gasexpress-frontend` y `gasexpress-backend`.
2. El contenido de la carpeta `frontend/` va en la **raíz** del repo frontend; el de `backend/` en la **raíz** del repo backend (el `pom.xml`, `compose.yaml` y `Dockerfile` deben quedar en la raíz).
3. Antes de subir, comprueba que **no** subes secretos ni basura: ya están ignorados `.env`, `target/`, `data/`, `node_modules/`.
4. Desde cada carpeta:
```
git init
git add .
git commit -m "feat: versión inicial EV3"
git branch -M main
git remote add origin https://github.com/TU_USUARIO/gasexpress-backend.git
git push -u origin main
```
5. **Reparto de trabajo (IE1.3.1):** que cada integrante haga sus propios commits con mensajes claros (`feat:`, `fix:`, `test:`, `docs:`). Ejemplo de reparto: una hace pruebas + documentación del backend y despliegue; la otra frontend (pantallas, validaciones) y pruebas del frontend. Usa ramas y *Pull Requests* si pueden, y crea *Issues* con las tareas asignadas. El historial debe mostrar a las dos.
6. Si el repo fuera privado, la EC2 no podría clonarlo sin credenciales: déjalos **públicos** (así lo pide la pauta).

# 3. (Recomendado) Prueba rápida en tu PC con Docker Desktop
Sirve para detectar errores antes de gastar saldo de AWS. Con Docker Desktop abierto, en PowerShell, dentro de la carpeta `backend`:
```
$gitBash = "$env:ProgramFiles\Git\bin\bash.exe"
& $gitBash configurar.sh local
& $gitBash desplegar.sh
& $gitBash desplegar.sh web ..\frontend
& $gitBash desplegar.sh check
```
Abre http://localhost. Para detener: `& $gitBash desplegar.sh down`. (Si el puerto 80 o 443 está ocupado, ciérralo antes.) Si esto funciona, en EC2 funcionará igual.

# 4. Crear la EC2 (consola AWS)
1. **EC2 → Instances → Launch instances.** Nombre: `gasexpress-equipo`.
2. **AMI:** Ubuntu Server 24.04 LTS (x86_64). **Tipo:** `t3.large`. **Disco:** 30 GiB gp3.
3. **Key pair:** elige la del laboratorio (por ejemplo `vockey`) o crea una y descarga el `.pem`. Guárdalo privado; **no lo subas a Git**.
4. **Red:** subred pública con IPv4 pública automática.
5. **Security group (reglas de entrada):**

| Puerto | Origen | Para qué |
|---|---|---|
| 22 (SSH) | My IP | Conectarte |
| 80 (HTTP) | Anywhere (0.0.0.0/0) | Ver la tienda |
| 443 (HTTPS) | Anywhere | Solo si usas HTTPS (sección 7) |
| 8080–8084, 3306 | **ninguna regla** | Los servicios son internos |

6. **Launch.** Espera a *Running* y *2/2 checks*.
7. **Elastic IP (recomendado):** EC2 → Elastic IPs → Allocate → Associate a tu instancia. Así la dirección no cambia si apagas y enciendes la máquina. Anota la IP (ej. `3.92.180.55`).

# 5. Instalar y levantar el backend en la EC2
Conéctate (desde PowerShell, en la carpeta donde está tu `.pem`):
```
ssh -i clave.pem ubuntu@IP_PUBLICA
```
Ya dentro de la EC2, ejecuta **uno por uno**:
```
sudo apt-get update
sudo apt-get install -y git curl openssl
git clone https://github.com/TU_USUARIO/gasexpress-backend.git
git clone https://github.com/TU_USUARIO/gasexpress-frontend.git
cd gasexpress-backend
chmod +x *.sh
sudo bash instalar-docker-ubuntu.sh
sudo docker compose version
```
Ahora configura (elige UNA de las dos modalidades; la HTTPS es mejor porque las contraseñas viajan cifradas):

**Modalidad A — HTTP por IP (la más simple):**
```
./configurar.sh http IP_PUBLICA
```
**Modalidad B — HTTPS gratis con sslip.io (recomendada):** reemplaza los puntos de la IP por guiones. Ejemplo con 3.92.180.55:
```
./configurar.sh https 3-92-180-55.sslip.io
```
(Requiere abrir el puerto 443 en el security group. Caddy consigue el certificado solo.)

Luego levanta todo:
```
sudo ./desplegar.sh                       # construye imágenes e inicia (el primer build tarda varios minutos)
sudo ./desplegar.sh web ../gasexpress-frontend   # compila React y lo publica
sudo ./desplegar.sh check                 # verifica catálogo, CORS y login real
```
Debes ver **9 servicios healthy** (4 MySQL + 4 microservicios + gateway) y `check completado`. Si el build se queda sin memoria: `free -h` y `df -h`.

Contraseñas iniciales (solo en tu terminal, **no las muestres en capturas**):
```
grep -E '^(ADMIN_PASSWORD|CLIENTE_PASSWORD)=' .env
```
Usuarios: `admin@gasexpress.cl` y `cliente@gasexpress.cl`.

**Video del inicio (IE1.1.1):** sube tu video a YouTube, copia la URL de *embed* (`https://www.youtube.com/embed/XXXX`), ponla en `.env` como `VITE_VIDEO_URL=...` y repite `sudo ./desplegar.sh web ../gasexpress-frontend`.

# 6. Probar que TODO funciona en la nube
Abre `http://IP_PUBLICA` (o `https://...sslip.io`). Prueba en este orden:

| # | Prueba | Resultado esperado |
|---|---|---|
| 1 | Ver Inicio y Productos | Se ven los 6 productos y el video |
| 2 | Registrarte con un correo nuevo | Cuenta creada; puedes iniciar sesión |
| 3 | Iniciar sesión y **recargar la página (F5)** | La sesión se mantiene (JWT + cookie de renovación) |
| 4 | Agregar al carrito → Finalizar compra → enviar el formulario | Pedido confirmado; el stock baja |
| 5 | Menú **Pedidos** | Aparece tu compra con estado *CONFIRMADO* |
| 6 | Con el cliente, intentar entrar a `/admin` | Te devuelve al Inicio (restricción por rol); sin sesión te manda a Ingresar |
| 7 | Iniciar como admin → **Admin** | Crear/editar/eliminar un producto |
| 8 | Admin → **Usuarios** | Crear usuario, cambiar rol, desactivar |
| 9 | Admin → **Pedidos** → *Marcar enviado* y luego *entregado* | El estado avanza |
| 10 | `https://.../swagger-ui.html` | Swagger con los 4 servicios; probar `GET /api/productos` |
| 11 | Reiniciar (`sudo ./desplegar.sh down` y luego `sudo ./desplegar.sh`) | Los datos y las cuentas siguen ahí (volúmenes) |

Esto cubre la rúbrica: CRUD + Swagger (IE3.2.1), autenticación con roles y JWT con renovación y persistencia (IE3.3.1), BD (IE3.1.1) y React responsive (IE2.1.1).

# 7. HTTPS, dominio propio y S3/CloudFront (opcional)
- **sslip.io** (sección 5, modalidad B) ya da HTTPS sin comprar dominio.
- Si el curso exige **S3 + CloudFront** para el frontend: React y la API deben estar bajo el **mismo sitio** (ej. `app.midominio.cl` y `api.midominio.cl`) por la cookie `SameSite=Strict`, compilar con `VITE_API_URL=https://api.midominio.cl/api`, y poner el origen de React en `FRONTEND_ORIGINS`. La opción de este proyecto (Caddy sirviendo React) evita ese problema y es la más simple; úsala salvo que el profesor pida S3.

# 8. Actualizar, apagar y cuidar el saldo
- **Actualizar tras cambios:**
```
cd ~/gasexpress-backend && git pull && sudo ./desplegar.sh
cd ~/gasexpress-frontend && git pull && cd ~/gasexpress-backend && sudo ./desplegar.sh web ../gasexpress-frontend
```
- **Al terminar cada sesión:** `sudo ./desplegar.sh down` (conserva datos) y en AWS: *Instance state → Stop*. El disco sigue cobrando poco. **No uses `down -v`** (borra los datos).
- Si apagas/enciendes y **no** usas Elastic IP, la IP cambia: vuelve a ejecutar la configuración (borra `.env` solo si aceptas perder contraseñas/datos) o usa Elastic IP desde el inicio.
- Al finalizar el ramo: termina la instancia y libera la Elastic IP, volúmenes y snapshots.
- **Evidencia para la entrega:** captura de `docker compose ps` (servicios healthy), resultado de `check`, y la tienda funcionando desde el navegador. Oculta contraseñas, cookies y tokens.

# 9. Si algo falla
| Síntoma | Qué revisar |
|---|---|
| Build "killed" / sin memoria | `free -h`, `df -h`; usa t3.large y 30 GiB |
| Un MySQL `unhealthy` | `sudo ./desplegar.sh logs db-usuarios`. Si cambiaste contraseñas del `.env` con volúmenes ya creados, no coinciden: `down -v` solo si no necesitas los datos |
| Un microservicio no queda healthy | `sudo ./desplegar.sh logs <servicio>` (seguridad, usuarios, ...) |
| La página abre pero sin productos | `./desplegar.sh web ...` no se ejecutó, o el gateway no está healthy |
| Login responde 403 "Origen no permitido" | `PUBLIC_URL` del `.env` no coincide con la dirección que usas en el navegador (http vs https, IP vs dominio) |
| Login OK pero se pierde al recargar | Estás en HTTPS con `COOKIE_SECURE=false` o en HTTP con `COOKIE_SECURE=true`; deben coincidir con la modalidad |
| No abre desde fuera | Security group: puerto 80 (y 443) abiertos a Anywhere |
| HTTPS no emite certificado | Puerto 443 abierto, nombre `...sslip.io` correcto, `sudo ./desplegar.sh logs web` |

# 10. Qué más falta para cumplir TODA la pauta (checklist final)

| Pendiente | Quién | Cómo |
|---|---|---|
| Repos públicos frontend y backend con commits de ambas | Ambas | Sección 2 |
| Ejecutar las pruebas y registrar resultados | Ambas | `cd backend; .\mvnw.cmd clean verify` y `cd frontend; npm run test:coverage`. Completa la tabla del documento de cobertura con los números reales y guarda capturas |
| Si alguna prueba falla | — | Envíame el nombre de la prueba y el mensaje; las ajusto |
| Video embebido | Tú | Sección 5 (`VITE_VIDEO_URL`) |
| Aclarar con el docente: la rúbrica menciona **Jasmine/Karma** para pruebas del frontend; usamos **Vitest** | Ambas | Preguntar si lo acepta; si no, se adaptan las pruebas |
| Documentos a entregar: ERS, Manual de usuario, Cobertura del testing, Documentación de APIs, APIs e Integración | Ambas | Ya redactados en `docs/` (.docx). Completa la tabla de cobertura y agrega la dirección de la nube |
| ZIP del frontend y ZIP del backend | Ambas | Se incluyen en la entrega |
| URL de la nube en la entrega y en el manual | Ambas | Tu dirección pública |

# 11. Cómo defender cada indicador en la presentación (60 % de la nota)
La presentación vale más que el encargo: explica **con tus palabras** y demuestra. Frases clave:

| Indicador | Qué mostrar y qué decir |
|---|---|
| **IE1.1** HTML5/CSS | "Uso etiquetas semánticas: header, nav, main, section, footer y `<article>` por cada producto; el video va en un iframe responsive." Muestra `ProductoCard.jsx` e `Inicio.jsx`. |
| **IE1.2** Formularios | "Cada campo tiene `<label>`, validación en vivo, `autocomplete` y sugerencias con `datalist` (asunto y categoría)." Muestra Login/Contacto. |
| **IE1.3** Git | Muestra el historial de commits de cada una y el reparto de tareas (Issues/ramas). |
| **IE2.1** React + Bootstrap | "Componentes reutilizables, rutas con react-router, React-Bootstrap con grillas y Navbar responsive." Abre en el celular o reduce la ventana. |
| **IE2.3** Pruebas front | "Vitest + Testing Library: pruebas del reducer, validaciones, storage, el cliente HTTP (`api.js`) y la app." Muestra la cobertura. |
| **IE3.1** Backend + BD | "Cinco servicios, cada uno con su base MySQL: usuarios, seguridad (sesiones), productos, ventas." Muestra `docker compose ps`. |
| **IE3.2** REST + Swagger | "CRUD de productos y usuarios, ventas con estados; documentado en Swagger." Abre `/swagger-ui.html` y ejecuta un GET y un POST. |
| **IE3.3** Auth y roles | "Login entrega un JWT firmado (RS256, 15 min) y una cookie httpOnly de renovación (7 días) que se rota. Los servicios validan la firma con la llave pública. El rol ADMIN/CLIENTE se verifica en el backend (403) y el frontend oculta/redirige. Al recargar, la sesión se recupera con el refresh." Demuestra el paso 3 y 6 de la sección 6. |
| **Nube** | "Una EC2 con Docker Compose; solo Caddy es público; los servicios y las bases están en red interna; secretos en `.env` generados al azar." |

**Preguntas típicas y respuestas cortas**
- *¿Por qué un Gateway?* Una sola entrada pública; los servicios internos no se exponen; centraliza CORS y rutas.
- *¿Por qué el JWT no se guarda en localStorage?* Un script malicioso (XSS) podría robarlo; va en memoria, y la renovación usa cookie httpOnly.
- *¿Qué es la Idempotency-Key?* Un identificador de la compra: si se repite por un corte de red, no se cobra ni descuenta stock dos veces.
- *¿Cómo hablan los microservicios?* Por HTTP interno `/internal/**` protegido con una clave compartida; el Gateway no publica esas rutas.
- *¿Qué pasa si un microservicio cae?* La API responde 503 con mensaje claro y la venta queda reintentable.
