#!/usr/bin/env bash
# Genera los secretos de producción en el archivo .env (raíz del proyecto).
# Requiere OpenSSL. De las claves PEM se guarda solo el contenido Base64, en una línea y sin espacios
# (el backend acepta la clave con o sin las líneas "-----BEGIN ...-----").
#
# IMPORTANTE: guarde una copia de CIFRADO_CLAVE y de las claves de firma.
# Si se pierden, los datos cifrados no se pueden leer y los contratos no se pueden verificar.
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -f .env ]; then
  echo "Ya existe .env: no se sobrescribe. Bórrelo primero si quiere generar secretos nuevos." >&2
  exit 1
fi

temporal=$(mktemp -d)
trap 'rm -rf "$temporal"' EXIT
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$temporal/privada.pem" 2>/dev/null
openssl pkey -in "$temporal/privada.pem" -pubout -out "$temporal/publica.pem"
una_linea() { grep -v -- '-----' "$1" | tr -d '\n'; }

umask 077
cat > .env <<FIN
# Secretos de producción generados el $(date +%F). NO subir a git.
DB_PASSWORD=$(openssl rand -hex 24)
JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')
CIFRADO_CLAVE=$(openssl rand -base64 32)
FIRMA_CLAVE_PRIVADA=$(una_linea "$temporal/privada.pem")
FIRMA_CLAVE_PUBLICA=$(una_linea "$temporal/publica.pem")
DEMO_HABILITADO=true
FIN

echo "Listo: secretos guardados en .env (solo lectura para su usuario)."
echo "Para Render, copie CIFRADO_CLAVE, FIRMA_CLAVE_PRIVADA y FIRMA_CLAVE_PUBLICA desde ese archivo."
