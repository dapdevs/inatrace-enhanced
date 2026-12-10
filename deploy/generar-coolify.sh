#!/usr/bin/env bash
# Arma el compose único que se pega en Coolify («Docker Compose Empty») a partir del stack base,
# las dos interfaces y el overlay de la institución. Así el servidor solo baja imágenes: no
# necesita acceso a este repositorio.
#
#   deploy/generar-coolify.sh fedecovera   # escribe deploy/fedecovera/coolify.yml
set -euo pipefail
cd "$(dirname "$0")"
inst="${1:?indicar la institución, por ejemplo: fedecovera}"
salida="$inst/coolify.yml"
tmp="$(mktemp)"; trap 'rm -f "$tmp"' EXIT

docker compose -f base/docker-compose.yml -f base/docker-compose.v2.yml -f "$inst/docker-compose.yml" \
               -f base/docker-compose.coolify.yml config --no-interpolate --no-normalize --no-path-resolution > "$tmp"
{
  echo "# GENERADO con deploy/generar-coolify.sh $inst — no editar a mano."
  echo "# Las variables se cargan en el panel de Coolify: ver $inst/.env.example."
  # - Coolify pone su propia red y no conserva los alias: el backend toma el nombre que busca la
  #   interfaz anterior.
  # - «permisos» corre y termina: exclude_from_hc evita que Coolify lo muestre como una caída.
  #   Es una clave de Coolify; para probar el archivo con docker compose hay que quitarla.
  sed -E -e '/^name:/d' -e 's/^(  |      )backend:/\1inatrace-be:/' \
         -e 's/SERVICE_URL_PROXY_8080=$/SERVICE_URL_PROXY_8080/' \
         -e 's/^  permisos:$/&\n    exclude_from_hc: true/' "$tmp" \
    | perl -0pe 's/- source: (\w+)\n\s+target: (\S+)\n\s+type: volume\n\s+volume: \{\}/- $1:$2/g'
} > "$salida"
echo "Escrito deploy/$salida"
