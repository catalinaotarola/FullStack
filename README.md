# GasExpress EV3 — Backend (microservicios) + Frontend (React)

Qué es este archivo: la entrada del proyecto. Explica las carpetas y cómo iniciarlo. El detalle completo está en `docs/GUIA_MICROSERVICIOS_GasExpress.md`.

## Carpetas
- `backend/` — Maven multimódulo: `common`, `seguridad` (8081), `usuarios` (8082), `productos` (8083), `ventas` (8084), `gateway` (8080).
- `frontend/` — tu app React (Vite), conectada al Gateway.
- `docs/` — guía de microservicios, guía de despliegue en AWS y documentos de entrega.

## Inicio rápido
1. `cd backend` → `.\mvnw.cmd -DskipTests package` → `.\iniciar-servicios.ps1`
2. `cd frontend` → `npm install` → `npm run dev` → abre http://localhost:5173
3. Cuentas: `admin@gasexpress.cl / Admin@123` · `cliente@gasexpress.cl / Cliente@123`

Requisitos: Java 17+ y Node 18+. Swagger: http://localhost:8080/swagger-ui.html

## Pruebas
- Backend: `cd backend` → `.\mvnw.cmd clean verify` (pruebas + informe JaCoCo en `<modulo>/target/site/jacoco/index.html`).
- Frontend: `cd frontend` → `npm run test:run` (o `npm run test:coverage`).
