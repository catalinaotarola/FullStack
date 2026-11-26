#!/usr/bin/env bash
# desplegar.sh: levanta y administra GasExpress con Docker Compose.
#   ./desplegar.sh            construye e inicia todo y espera a que esté saludable
#   ./desplegar.sh web <ruta> compila el frontend React (carpeta <ruta>) y lo publica en ./web
#   ./desplegar.sh check      prueba catálogo, CORS y login real a través de la entrada pública
#   ./desplegar.sh ps | logs <servicio> | down
set -euo pipefail
cd "$(dirname "$0")"
[ -f .env ] || { echo "Falta .env. Ejecuta primero ./configurar.sh"; exit 1; }
set -a; . ./.env; set +a
DC="docker compose"
SERVICIOS="db-seguridad db-usuarios db-productos db-ventas seguridad usuarios productos ventas gateway"
BASE="${PUBLIC_URL}"
[ "$DEPLOY_MODE" = "local" ] && BASE="http://localhost"

esperar() {
  echo "Esperando a que los servicios estén saludables (el primer build puede tardar varios minutos)..."
  for i in $(seq 1 60); do
    todos=1
    for s in $SERVICIOS; do
      id=$($DC ps -q "$s" 2>/dev/null || true)
      est=$([ -n "$id" ] && docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$id" || echo none)
      [ "$est" = "healthy" ] || todos=0
    done
    [ $todos = 1 ] && { echo "Todos los servicios están healthy."; return 0; }
    sleep 10
  done
  echo "Algunos servicios no quedaron healthy. Revisa: ./desplegar.sh ps  y  ./desplegar.sh logs <servicio>"; return 1
}

case "${1:-up}" in
  up)
    mkdir -p web
    [ -f web/index.html ] || echo '<h1>GasExpress</h1><p>Falta publicar el frontend: ./desplegar.sh web &lt;carpeta-frontend&gt;</p>' > web/index.html
    $DC config -q
    $DC up -d --build
    esperar
    $DC ps
    ;;
  web)
    front="${2:-}"; [ -d "$front" ] || { echo "Uso: ./desplegar.sh web <carpeta del frontend>"; exit 1; }
    front="$(cd "$front" && pwd)"
    echo "Compilando el frontend con VITE_API_URL=/api (mismo dominio que la API)..."
    docker run --rm -v "$front":/app -w /app -e VITE_API_URL=/api -e VITE_USE_API=true -e VITE_VIDEO_URL="${VITE_VIDEO_URL:-}" \
      node:20-alpine sh -c "npm ci && npm run build"
    rm -rf web && mkdir -p web && cp -r "$front/dist/." web/
    echo "Frontend publicado en ./web (Caddy lo sirve de inmediato)."
    ;;
  check)
    echo "1) Catálogo público:";            curl -fsSkL "$BASE/api/productos" | head -c 200; echo
    echo "2) Preflight CORS desde $PUBLIC_URL:"
    curl -fsSkL -X OPTIONS "$BASE/api/productos" -H "Origin: $PUBLIC_URL" -H "Access-Control-Request-Method: GET" -D - -o /dev/null | grep -i "access-control-allow-origin" || { echo "FALTA CORS"; exit 1; }
    echo "3) Login real del administrador:"
    r=$(curl -fsSkL -X POST "$BASE/api/auth/login" -H "Content-Type: application/json" -H "X-Requested-With: GasExpress" -H "Origin: $PUBLIC_URL" \
        -d "{\"usuario\":\"admin\",\"contrasena\":\"$ADMIN_PASSWORD\"}")
    echo "$r" | grep -q accessToken && echo "   OK: se recibió accessToken" || { echo "   FALLÓ el login"; exit 1; }
    echo "4) Swagger:"; curl -fsSkL -o /dev/null -w "   HTTP %{http_code}\n" "$BASE/swagger-ui.html"
    echo "check completado."
    ;;
  ps)   $DC ps ;;
  logs) shift; $DC logs --tail=100 "$@" ;;
  down) $DC down ;;
  *) echo "Comando desconocido"; exit 1 ;;
esac
