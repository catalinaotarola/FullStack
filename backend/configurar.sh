#!/usr/bin/env bash
# configurar.sh: crea el archivo .env (credenciales aleatorias + dirección pública). NUNCA sobrescribe un .env existente.
# Uso:
#   ./configurar.sh local                      -> http://localhost            (probar en tu PC con Docker Desktop)
#   ./configurar.sh http  <IP_PUBLICA>         -> http://<IP>                 (EC2 sin dominio; cookie sin HTTPS)
#   ./configurar.sh https <dominio>            -> https://<dominio>           (recomendado; ej. 3-92-180-55.sslip.io)
set -euo pipefail
cd "$(dirname "$0")"
modo="${1:-}"; host="${2:-}"
[ -f .env ] && { echo "Ya existe .env: no se modifica (borra el archivo si quieres empezar de cero)."; exit 0; }
case "$modo" in
  local)  public="http://localhost";  site=":80"; secure=false ;;
  http)   [ -n "$host" ] || { echo "Falta la IP pública"; exit 1; }; public="http://$host"; site=":80"; secure=false ;;
  https)  [ -n "$host" ] || { echo "Falta el dominio"; exit 1; }; public="https://$host"; site="$host"; secure=true ;;
  *) echo "Uso: ./configurar.sh local | http <IP> | https <dominio>"; exit 1 ;;
esac
gen() { openssl rand -hex 12; }
cat > .env <<EOF
# .env generado por configurar.sh — NO lo subas a Git ni lo muestres en capturas.
DEPLOY_MODE=$modo
PUBLIC_URL=$public
SITE_ADDRESS=$site
COOKIE_SECURE=$secure
DB_ROOT_PASSWORD=$(gen)
DB_SEGURIDAD_PASSWORD=$(gen)
DB_USUARIOS_PASSWORD=$(gen)
DB_PRODUCTOS_PASSWORD=$(gen)
DB_VENTAS_PASSWORD=$(gen)
INTERNAL_API_KEY=$(openssl rand -hex 24)
ADMIN_PASSWORD=Adm-$(gen)
CLIENTE_PASSWORD=Cli-$(gen)
# Opcional: URL de embed del video de presentación (ej. https://www.youtube.com/embed/XXXX). Se aplica al compilar el frontend.
VITE_VIDEO_URL=
EOF
chmod 600 .env
echo ".env creado ($modo, $public)."
echo "Contraseñas iniciales (guárdalas): grep -E '^(ADMIN|CLIENTE)_PASSWORD=' .env"
