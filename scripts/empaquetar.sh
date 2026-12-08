#!/usr/bin/env bash
# Construye un único JAR con el backend y el frontend compilado dentro.
# Resultado: backend/target/chatbot-*.jar  (se ejecuta con: java -jar backend/target/chatbot-*.jar)
#
# Variable opcional MVN: comando de Maven a usar (por defecto ./mvnw, o "mvn" si se prefiere).
set -euo pipefail
cd "$(dirname "$0")/.."

echo "==> Compilando el frontend"
(cd frontend && npm ci && npm run build)

echo "==> Copiando el frontend al backend (src/main/resources/static)"
rm -rf backend/src/main/resources/static
mkdir -p backend/src/main/resources/static
cp -R frontend/dist/. backend/src/main/resources/static/

echo "==> Empaquetando el backend"
(cd backend && ${MVN:-./mvnw} -q -DskipTests package)

ls -lh backend/target/chatbot-*.jar
