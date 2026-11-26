#!/usr/bin/env bash
# iniciar-servicios.sh — Lanza los 5 microservicios en segundo plano (Linux/Mac). Los logs quedan en ./logs/<servicio>.log.
# Antes compila UNA vez:  ./mvnw -DskipTests package     Para detener todo:  pkill -f 'gasexpress|/target/.*-1.0.0.jar'
cd "$(dirname "$0")" || exit 1
mkdir -p logs
for s in seguridad usuarios productos ventas gateway; do
  [ -f "$s/target/$s-1.0.0.jar" ] || { echo "Falta $s/target/$s-1.0.0.jar. Ejecuta: ./mvnw -DskipTests package"; exit 1; }
  nohup java -jar "$s/target/$s-1.0.0.jar" > "logs/$s.log" 2>&1 &
  echo "iniciado $s (pid $!)"
  sleep 2
done
echo "Listo. Espera ~30 s y abre http://localhost:8080/swagger-ui.html"
