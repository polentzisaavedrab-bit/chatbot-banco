# Despliegue

El backend (Spring Boot) y el frontend (React compilado) se publican como **una sola aplicación**:
el JAR sirve la página en `/` y la API en `/api`. Al estar en el mismo dominio no se necesita CORS.

```
Navegador ──HTTPS──▶ Aplicación (Spring Boot + React)  ──▶  PostgreSQL
                     · /            → index.html (React)        · datos personales cifrados (AES-256-GCM)
                     · /verificar   → index.html                 · PDF de contratos cifrados
                     · /api/**      → API REST (JWT)
```

Hay tres formas de ejecutarla, según el uso:

| Opción | Para qué | Base de datos | Requiere |
|---|---|---|---|
| A. JAR local | Presentación sin internet | H2 en memoria (se borra al cerrar) | Java 21, Node 22 |
| B. Docker Compose | Producción en un servidor propio | PostgreSQL (persistente) | Docker |
| C. Render | Publicar en internet con HTTPS | PostgreSQL de Render | Cuenta en Render y repositorio en GitHub |

## A. JAR local (demostración)

```bash
./scripts/empaquetar.sh                      # usa ./mvnw; con Maven instalado: MVN=mvn ./scripts/empaquetar.sh
java -jar backend/target/chatbot-0.0.1-SNAPSHOT.jar
```

Abrir http://localhost:8080. Usa el perfil de desarrollo: H2 en memoria, usuario de demostración y claves RSA
temporales (los contratos solo se pueden verificar mientras la aplicación siga abierta).

## B. Docker Compose (producción con PostgreSQL)

```bash
./scripts/generar-secretos.sh   # crea .env con contraseñas y claves (no se sube a git)
docker compose up --build
```

Abrir http://localhost:8080. Los datos quedan en el volumen `datos` y sobreviven a reinicios.

## C. Render (internet, HTTPS)

1. Subir el proyecto a un repositorio de GitHub (sin el archivo `.env`).
2. Ejecutar `./scripts/generar-secretos.sh` en su computador para obtener las claves.
3. En Render: **New → Blueprint**, elegir el repositorio. Render lee `render.yaml` y crea:
   - la aplicación web (`chatbot-banco-tain`), construida con el `Dockerfile`;
   - la base de datos PostgreSQL (`chatbot-db`), conectada automáticamente;
   - `JWT_SECRET`, generado automáticamente.
4. Cuando pida los valores, copiar desde `.env`: `CIFRADO_CLAVE`, `FIRMA_CLAVE_PRIVADA` y `FIRMA_CLAVE_PUBLICA`.
5. Esperar a que termine el despliegue y abrir la URL `https://chatbot-banco-tain.onrender.com` (o la que asigne Render).
   La URL pública aparece sola en el pie de los contratos (variable `RENDER_EXTERNAL_URL`).

> **Plan gratuito:** la aplicación se suspende tras 15 minutos sin uso y tarda cerca de un minuto en despertar.
> Abrirla unos minutos antes de la presentación. La base de datos gratuita expira a los 30 días.

## Variables de entorno (perfil `prod`)

| Variable | Obligatoria | Descripción |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Sí | `prod` (ya viene en el Dockerfile) |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Sí | Conexión a PostgreSQL |
| `JWT_SECRET` | Sí | Clave de los tokens (mínimo 32 caracteres) |
| `CIFRADO_CLAVE` | Sí | Clave AES-256 en Base64 (32 bytes) para datos personales y contratos |
| `FIRMA_CLAVE_PRIVADA`, `FIRMA_CLAVE_PUBLICA` | Sí | Claves RSA del banco (PEM, con o sin encabezados) |
| `PORT` | No | Puerto HTTP (por defecto 8080; Render lo define solo) |
| `FRONTEND_URL` | No | URL pública para el pie del contrato |
| `DEMO_HABILITADO`, `DEMO_PASSWORD` | No | Crea el usuario de demostración (por defecto desactivado) |
| `CORS_ORIGINS` | No | Solo si el frontend se publica en otro dominio |

Si falta una variable obligatoria, **la aplicación no inicia** y el registro indica cuál falta
(por ejemplo `Could not resolve placeholder 'JWT_SECRET'`). Así nunca queda funcionando con claves de prueba.

## Diferencias entre desarrollo y producción

| | Desarrollo | Producción (`prod`) |
|---|---|---|
| Base de datos | H2 en memoria | PostgreSQL; tablas creadas o actualizadas al iniciar |
| Catálogo inicial | Se carga en cada inicio | Se carga solo la primera vez (no se duplica) |
| Consola H2 | `/h2-console` | Desactivada |
| Secretos | Valores de desarrollo en `application.properties` | Variables de entorno, sin valores por defecto |
| Claves RSA | Temporales si no se definen | Obligatorias |
| Usuario demo | Activado | Desactivado salvo `DEMO_HABILITADO=true` |
| IP del cliente | Directa | Se lee de `X-Forwarded-For` del proxy HTTPS |

## Respaldo de claves

Guarde una copia segura de `CIFRADO_CLAVE` y de las claves de firma. Si se pierden:
- los datos personales y los PDF guardados **no se pueden descifrar**;
- los contratos ya firmados **no se pueden verificar** con una clave pública nueva.

## Cómo se verificó

- El JAR con el perfil `prod` se probó contra un PostgreSQL local:
  - se completó una venta en el navegador hasta firmar;
  - después de reiniciar, el contrato siguió verificándose como auténtico y el catálogo no se duplicó;
  - en la base de datos, el teléfono y el PDF aparecen cifrados (`v1:…`).
- Sin `JWT_SECRET`, la aplicación se niega a iniciar.
- `scripts/generar-secretos.sh` se probó y sus claves funcionan con el backend.
- **No se probaron aquí** la construcción con Docker ni el despliegue en Render (no hay Docker en el equipo
  de desarrollo ni una cuenta de Render). Antes de la presentación, ejecute la opción B o C una vez para confirmarlo.
