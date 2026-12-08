# Plan y casos de prueba

Este documento resume cómo se probó el chatbot: qué se prueba de forma automática, con qué herramienta
y qué casos cubre cada requisito del examen.

## Cómo ejecutar

```bash
# Backend: 136 pruebas (JUnit 5, Spring Boot Test, MockMvc) + informe de cobertura JaCoCo
cd backend && mvn test
open target/site/jacoco/index.html

# Frontend: 40 pruebas (Vitest + Testing Library en jsdom) + cobertura
cd frontend && npm test
npm run coverage
```

| Parte | Pruebas | Cobertura de líneas | Cobertura de ramas |
|---|---|---|---|
| Backend (Java) | 136 | 96,4 % | 83,9 % |
| Frontend (React) | 40 | 84,5 % | 86,3 % |

## Niveles de prueba

| Nivel | Qué valida | Ejemplos |
|---|---|---|
| **Unitarias** | Lógica aislada, sin base de datos ni servidor | `RutTest`, `TextNormalizerTest`, `EntityExtractorTest`, `ReglasIntentClassifierTest`, `CifradoServiceTest`, `FirmaDigitalServiceTest`, `ContratoPdfGeneratorTest`, `utils.test.js` |
| **Integración** | Servicios con Spring, JPA y base H2 real | `FlujoVentaTest`, `FlujoVentaCasosTest`, `ProductoServiceTest` |
| **API (HTTP)** | Endpoints con seguridad, validación y JSON | `AuthControllerTest`, `ChatControllerTest`, `ClienteControllerTest`, `ContratoControllerTest`, `CatalogoControllerTest` |
| **Punta a punta** | La venta completa solo por la API, como el frontend | `RecorridoCompletoTest` |
| **Componentes** | Interfaz React con el backend simulado | `ChatWindow`, `LoginForm`, `FormularioDatos`, `FirmaContrato`, `MessageBubble`, `VerificarPage` |
| **Manual** | Flujo real en el navegador | Ver sección "Pruebas manuales" |

## Casos por requisito

### R1. Responder preguntas frecuentes

| ID | Caso | Resultado esperado | Prueba |
|---|---|---|---|
| FAQ-01 | "¿Cuál es el horario de atención?" | Responde 9:00 a 14:00 | `ChatControllerTest` |
| FAQ-02 | "¿Qué tasa tiene el crédito?" | 18,5% anual | `ChatControllerTest` |
| FAQ-03 | Errores de tipeo ("contartar", "credito") | Se entiende igual (distancia de edición) | `TextNormalizerTest`, `ReglasIntentClassifierTest` |
| FAQ-04 | "Quiero saber del Crédito de Consumo" | Detalle del producto, no una FAQ | `ChatControllerTest` |
| FAQ-05 | "Necesito ayuda" | Menú de ayuda (no una FAQ parecida) | `ChatControllerTest` |
| FAQ-06 | Texto sin sentido | "No entendí" con opciones | `ChatControllerTest` |
| FAQ-07 | Pregunta en medio de la venta | Responde y retoma el paso pendiente | `FlujoVentaTest`, `FlujoVentaCasosTest` |

### R2. Guiar la venta con información detallada

| ID | Caso | Resultado esperado | Prueba |
|---|---|---|---|
| VEN-01 | Crédito paso a paso (monto, plazo) | Resumen con cuota (sistema francés) | `FlujoVentaTest` |
| VEN-02 | Todo en un mensaje ("3 millones a 36 meses") | Salta directo al resumen | `FlujoVentaTest` |
| VEN-03 | Montos en palabras ("medio millón", "300 lucas") | Se extrae el monto | `EntityExtractorTest` |
| VEN-04 | Monto o plazo fuera de rango | Mensaje con el rango permitido | `FlujoVentaTest`, `FlujoVentaCasosTest`, `CatalogoControllerTest` |
| VEN-05 | Tarjeta, cuenta vista y depósito | Pide solo los datos que aplican | `FlujoVentaCasosTest` |
| VEN-06 | Cambiar de producto o de monto | Actualiza sin perder el avance | `FlujoVentaTest`, `FlujoVentaCasosTest` |
| VEN-07 | "No" o "Cancelar" en cualquier paso | Vuelve al inicio | `FlujoVentaTest`, `FlujoVentaCasosTest` |
| VEN-08 | Cuota mayor al 50 % del ingreso | No se aprueba; sugiere otro monto o plazo | `FlujoVentaTest` |

### R3. Autenticar al cliente y proteger sus datos

| ID | Caso | Resultado esperado | Prueba |
|---|---|---|---|
| AUT-01 | Registro | Contraseña guardada como hash BCrypt | `AuthControllerTest` |
| AUT-02 | RUT con dígito verificador incorrecto | Rechazado (backend y frontend) | `RutTest`, `AuthControllerTest`, `LoginForm.test` |
| AUT-03 | Contraseña incorrecta / RUT inexistente | Mismo mensaje en ambos casos | `AuthControllerTest` |
| AUT-04 | 5 intentos fallidos | Cuenta bloqueada 15 minutos (HTTP 423) | `AuthControllerTest` |
| AUT-05 | Datos personales sin sesión | Se pide iniciar sesión (401 en la API) | `FlujoVentaTest`, `ClienteControllerTest` |
| AUT-06 | Otro usuario usa la misma conversación | No ve los datos del primero | `FlujoVentaTest` |
| AUT-07 | Cierra sesión antes de firmar | Vuelve a pedir identificación, sin mostrar el contrato | `FlujoVentaCasosTest` |
| DAT-01 | Datos personales en la base de datos | Cifrados con AES-256-GCM (`v1:...`) | `ClienteControllerTest`, `CifradoServiceTest` |
| DAT-02 | Dato cifrado alterado o clave distinta | El descifrado falla | `CifradoServiceTest` |
| DAT-03 | Menor de edad, celular inválido, sin consentimiento | Rechazado con mensaje por campo | `ClienteControllerTest`, `FormularioDatos.test` |

### R4. Firma digital del contrato

| ID | Caso | Resultado esperado | Prueba |
|---|---|---|---|
| FIR-01 | Borrador del contrato | PDF con marca "BORRADOR", datos del titular y cláusulas | `ContratoControllerTest`, `ContratoPdfGeneratorTest` |
| FIR-02 | Contrato de otra persona | 404 (no revela que existe) | `ContratoControllerTest` |
| FIR-03 | Firma vacía, imagen inválida o sin aceptar | Rechazada | `ContratoControllerTest`, `FirmaContrato.test` |
| FIR-04 | Firma válida | PDF sellado con RSA/SHA-256, guardado cifrado | `ContratoControllerTest` |
| FIR-05 | Firmar dos veces | 409 Conflicto | `ContratoControllerTest` |
| FIR-06 | Verificar el PDF original | Auténtico | `ContratoControllerTest`, `RecorridoCompletoTest` |
| FIR-07 | Verificar un PDF con un byte cambiado | No válido | `ContratoControllerTest` |
| FIR-08 | Firma con otra clave RSA | No válida | `FirmaDigitalServiceTest` |
| FIR-09 | Cancelar antes de firmar | Contrato ANULADO | `FlujoVentaTest` |

## Pruebas manuales (navegador)

Realizadas con el backend y el frontend en ejecución y el usuario de demostración.

| ID | Pasos | Resultado |
|---|---|---|
| MAN-01 | Abrir el chat, "Ver productos", "Ver detalles" de un producto | ✔ Tarjetas y detalle correctos |
| MAN-02 | "Simular crédito de 2 millones a 24 meses" → "Sí, continuar" | ✔ Pide iniciar sesión dentro del chat |
| MAN-03 | Iniciar sesión con contraseña incorrecta | ✔ "RUT o contraseña incorrectos" |
| MAN-04 | Iniciar sesión correctamente | ✔ Formulario de datos con el titular |
| MAN-05 | Enviar el formulario vacío | ✔ Errores bajo cada campo |
| MAN-06 | Completar datos → "Modificar mis datos" | ✔ El formulario vuelve con los datos cargados |
| MAN-07 | "Sí, firmar" → dibujar firma → aceptar → "Firmar contrato" | ✔ Contrato firmado, botón de descarga |
| MAN-08 | Descargar el PDF y subirlo en "Verificar contrato" | ✔ Auténtico; una copia modificada no es válida |
| MAN-09 | Cerrar sesión en medio de la venta | ✔ El chat vuelve a pedir identificación |
| MAN-10 | Ir a "Verificar contrato" y volver al chat | ✔ La conversación se mantiene |

## Errores encontrados por las pruebas

| Error | Cómo se detectó | Corrección |
|---|---|---|
| "¿Cuáles…?" se normalizaba como "cuale" y no encontraba la FAQ | `TextNormalizerTest` | Quitar palabras vacías antes de pasar a singular |
| La FAQ se elegía por las palabras del nombre del producto | Prueba manual | Se ignoran esas palabras al buscar la FAQ |
| "¿Es seguro contratar por este chat?" iniciaba una venta | `ChatControllerTest` | Una pregunta con FAQ se responde primero |
| Estado compartido entre pruebas | Pruebas que fallaban según el orden | Cada prueba usa una sesión nueva |
| "Necesito ayuda" respondía la FAQ "¿Qué necesito para contratar?" | `ChatControllerTest` (fase 6) | Una coincidencia débil no tapa una intención clara |
