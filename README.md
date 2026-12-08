# Chatbot de ventas – Taller de Integración

Chatbot para una institución financiera: preguntas frecuentes, venta guiada,
autenticación del cliente y firma digital del contrato.

| Parte | Tecnología |
|---|---|
| `backend/` | Java 21 · Spring Boot 4 · Spring Security · JPA · H2 |
| `frontend/` | React 19 · Vite · axios · react-router |

## Requisitos

- JDK 21 (en este equipo: `/opt/homebrew/opt/openjdk@21`)
- Maven 3.9+ y Node 20+

## Cómo ejecutar

Backend (puerto 8080):

```bash
cd backend
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
mvn spring-boot:run
```

Frontend (puerto 5173, redirige `/api` al backend):

```bash
cd frontend
npm install
npm run dev
```

Abrir http://localhost:5173. Arriba a la derecha debe decir **Backend conectado**.

- Comprobar el backend: http://localhost:8080/api/health
- Consola de base de datos: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:chatbotdb`, usuario `sa`)

## API

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/health` | Estado del backend |
| GET | `/api/productos` | Lista de productos |
| GET | `/api/productos/{codigo}` | Detalle de un producto |
| GET | `/api/productos/{codigo}/simulacion?monto=&plazo=` | Cuota mensual de un crédito (sistema francés) |
| GET | `/api/faqs` | Preguntas frecuentes |
| POST | `/api/chat` | Conversación: `{ sessionId, mensaje }` → `{ respuesta, opciones, productos, resumen, estado, accion }` |
| POST | `/api/auth/registro` | Crear cuenta: `{ rut, nombre, email, password }` → `{ token, expiraEn, usuario }` |
| POST | `/api/auth/login` | Iniciar sesión: `{ rut, password }` → `{ token, expiraEn, usuario }` |
| GET | `/api/auth/me` | Datos del usuario del token (requiere `Authorization: Bearer <token>`) |
| GET | `/api/clientes/me/datos` | Datos personales del cliente del token (404 si aún no los registra) |
| GET | `/api/contratos/{folio}` | Estado del contrato, hash SHA-256 y firma del banco (solo el dueño) |
| GET | `/api/contratos/{folio}/pdf` | PDF del contrato: borrador con marca de agua o firmado (solo el dueño) |
| POST | `/api/contratos/{folio}/firma` | Firmar: `{ firmaImagen: "data:image/png;base64,…", aceptaCondiciones: true }` |
| POST | `/api/contratos/verificar` | **Público.** Sube un PDF (`multipart`, campo `archivo`) y dice si es auténtico |
| GET | `/api/contratos/clave-publica` | **Público.** Clave pública RSA del banco (PEM) |
| PUT | `/api/clientes/me/datos` | Guardar datos personales: `{ fechaNacimiento, telefono, direccion, comuna, region, ocupacion, ingresoMensual, aceptaTratamientoDatos }` |

Los productos y preguntas frecuentes se cargan desde `backend/src/main/resources/data.sql`.

### Cómo entiende el chatbot (PLN)

Todo pasa por `NlpService.analizar(mensaje)`, que produce un `AnalisisMensaje`:

1. `TextNormalizer`: minúsculas, sin tildes ni signos, quita palabras vacías, reduce plurales
   y tolera errores de tipeo (distancia de edición: "contartar" ≈ "contratar").
2. `ReglasIntentClassifier` (implementa `IntentClassifier`): detecta intenciones como
   CONTRATAR, SIMULAR, CONFIRMAR, CANCELAR o CAMBIAR. Se podría cambiar por una API externa de PLN
   implementando la misma interfaz.
3. `EntityExtractor`: extrae montos y plazos ("$1.500.000", "2 millones", "medio millón", "dos años").
4. `ProductoService.detectar`: reconoce el producto por sus sinónimos y su nombre.
5. `FaqService.buscarMejor`: elige la pregunta frecuente con más palabras clave en común.

### Flujo de venta (máquina de estados)

`ChatService` guarda el estado de cada conversación (`ConversacionStore`, en memoria, 30 min) y
`FlujoVenta` avanza por los pasos:

```
INICIO → SELECCION_PRODUCTO → SIMULACION → CONFIRMACION → AUTENTICACION
       → DATOS_PERSONALES → RESUMEN_CONTRATO → FIRMA → FINALIZADO
```

- Si el primer mensaje ya trae los datos ("préstamo de 2 millones a 24 meses"), salta directo al resumen.
- Una pregunta en medio de la venta se responde sin perder el avance ("Continuemos: …").
- "Cancelar" vuelve al inicio desde cualquier paso; "Cambiar monto" vuelve a la simulación.
- En DATOS_PERSONALES el frontend muestra un formulario; al guardarlo (`PUT /api/clientes/me/datos`) avisa
  por el chat y se avanza al resumen del contrato. Solo cuentan datos guardados después de pedir el formulario,
  así el cliente siempre confirma sus datos en cada contratación.
- **Evaluación del crédito**: si la cuota supera el 50% del ingreso mensual, no se aprueba y se sugiere
  un monto menor o un plazo más largo.
- RESUMEN_CONTRATO muestra condiciones del producto y datos del titular; "Modificar mis datos" vuelve al formulario.
- Al aceptar se crea el contrato (FIRMA). El cliente lo revisa en PDF, dibuja su firma y la envía; el frontend
  avisa por el chat y la conversación pasa a FINALIZADO con el botón para descargar el PDF firmado.
  Si cancela antes de firmar, el contrato queda ANULADO. Después se puede seguir conversando o contratar otro producto.

## Seguridad y autenticación

- **Contraseñas** guardadas solo como hash **BCrypt** (con sal); nunca en texto plano.
- **Token JWT** firmado con HMAC-SHA256, válido 30 minutos. La clave se define con la variable de
  entorno `JWT_SECRET` (mínimo 32 caracteres); la de `application.properties` es solo para desarrollo.
- **API sin sesión de servidor**: cada petición se identifica con `Authorization: Bearer <token>`.
  Rutas públicas: salud, registro/login, productos, preguntas frecuentes y chat. El resto exige token (401).
- **Bloqueo por fuerza bruta**: 5 intentos fallidos bloquean la cuenta 15 minutos.
- **Sin filtrar información**: el error de login es el mismo si el RUT no existe o la contraseña es incorrecta.
- **Validación**: RUT con dígito verificador (módulo 11), correo y contraseña (8+ caracteres, letras y números),
  en el backend (`@RutValido`, Bean Validation) y también en el frontend.
- **Conversación ligada al cliente**: una vez identificado, solo ese cliente puede continuar la venta;
  si cierra sesión o el token expira, el chat vuelve a pedir el inicio de sesión antes de los datos personales.
- **Auditoría**: registros `AUDITORIA` en el log para registro, logins exitosos/fallidos, bloqueos y
  cambios de datos personales, contratos creados, firmados y anulados (sin los datos en sí).
- En el navegador el token se guarda en `sessionStorage` (se borra al cerrar la pestaña).

### Datos personales cifrados

- Fecha de nacimiento, teléfono, dirección, comuna, región, ocupación e ingreso se guardan cifrados con
  **AES-256-GCM** (`CifradoService`), de forma transparente mediante conversores JPA (`@Convert`).
  En la consola H2 (`/h2-console`, tabla `CLIENTE`) solo se ven valores `v1:...` ilegibles.
- Cada valor usa un IV aleatorio (el mismo dato cifrado dos veces da resultados distintos) y GCM detecta
  cualquier modificación del valor guardado.
- La clave se define con la variable de entorno `CIFRADO_CLAVE` (32 bytes en Base64, generar con
  `openssl rand -base64 32`); la de `application.properties` es solo para desarrollo.
- La API usa siempre el id del token (`/me`): nadie puede leer ni modificar datos de otra persona.
- Validaciones: mayor de 18 años, celular chileno, campos obligatorios y **consentimiento** explícito
  para el tratamiento de datos (Ley 19.628), cuya fecha queda registrada.

### Contrato y firma digital

1. **Borrador**: `ContratoPdfGenerator` (Apache PDFBox) arma el PDF con partes, condiciones, cláusulas
   (Leyes 18.010, 19.496, 19.628 y 19.799) y marca de agua "BORRADOR".
2. **Firma del cliente** (firma electrónica simple): el cliente ya está autenticado con RUT y contraseña,
   acepta el contrato y dibuja su firma en un lienzo (`PadFirma`, Pointer Events: mouse, dedo o lápiz).
   El backend valida que la imagen sea un PNG real y no esté vacía.
3. **Sello del banco**: se genera el PDF definitivo con la imagen de la firma, fecha y hora; se calcula su
   **hash SHA-256** y se firma con la **clave privada RSA-2048** del banco (`SHA256withRSA`).
   Se guardan el PDF (cifrado con AES), el hash, la firma, la fecha y la IP.
4. **Verificación** (página `/verificar`, pública): se sube el PDF, se calcula su hash, se busca el contrato
   y se valida la firma con la clave pública. Cambiar un solo byte del archivo hace que la verificación falle.
   También se puede verificar con OpenSSL usando `/api/contratos/clave-publica`.

Claves RSA: variables `FIRMA_CLAVE_PRIVADA` y `FIRMA_CLAVE_PUBLICA` (PEM, ver comentarios en
`application.properties`). Si no se definen, se genera un par temporal al iniciar (solo desarrollo).

**Usuario de demostración:** se crea al iniciar; su RUT y contraseña están en
`backend/src/main/resources/application.properties` (`app.demo.*`). Desactivar con `app.demo.habilitado=false`.

## Despliegue

Backend y frontend se publican juntos en un solo JAR (o imagen Docker), en el mismo dominio:

```bash
./scripts/empaquetar.sh && java -jar backend/target/chatbot-0.0.1-SNAPSHOT.jar   # demo local con H2
./scripts/generar-secretos.sh && docker compose up --build                       # producción con PostgreSQL
```

También incluye `render.yaml` para publicarlo en Render con HTTPS. El perfil `prod` usa PostgreSQL,
exige todos los secretos por variables de entorno y desactiva la consola H2 y el usuario demo.
Detalles, variables y pasos en [docs/DESPLIEGUE.md](docs/DESPLIEGUE.md).

## Pruebas

```bash
cd backend && mvn test          # 136 pruebas + cobertura JaCoCo (target/site/jacoco/index.html)
cd frontend && npm test         # 40 pruebas con Vitest y Testing Library
cd frontend && npm run coverage # cobertura del frontend (carpeta coverage/)
cd frontend && npm run lint && npm run build
```

Cobertura: backend 96 % de líneas, frontend 84 %. Incluye una prueba de punta a punta (`RecorridoCompletoTest`)
que recorre la venta completa solo por la API. El detalle de casos por requisito, las pruebas manuales y los
errores encontrados están en [docs/PRUEBAS.md](docs/PRUEBAS.md).

## Estado

- [x] Fase 0 – Estructura del proyecto
- [x] Fase 1 – Productos y preguntas frecuentes
- [x] Fase 2 – PLN y flujo de conversación
- [x] Fase 3 – Autenticación (JWT + BCrypt)
- [x] Fase 4 – Datos personales cifrados
- [x] Fase 5 – Contrato PDF y firma digital
- [x] Fase 6 – Pruebas
- [x] Fase 7 – Despliegue
