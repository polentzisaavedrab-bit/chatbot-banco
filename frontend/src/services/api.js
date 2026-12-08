import axios from 'axios'

/**
 * Cliente HTTP único para hablar con el backend.
 * Si hay sesión iniciada, agrega "Authorization: Bearer <token>" a cada petición.
 */
const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? '/api',
  headers: { 'Content-Type': 'application/json' },
})

let tokenActual = null
let alExpirarSesion = () => {}

export function setToken(token) {
  tokenActual = token
}

/** Función que se llama cuando el backend responde 401 a una petición con token (sesión vencida). */
export function onSesionExpirada(callback) {
  alExpirarSesion = callback
}

api.interceptors.request.use((config) => {
  if (tokenActual) config.headers.Authorization = `Bearer ${tokenActual}`
  return config
})

api.interceptors.response.use(
  (r) => r,
  (error) => {
    if (error.response?.status === 401 && error.config?.headers?.Authorization) alExpirarSesion()
    return Promise.reject(error)
  },
)

/** Mensaje de error legible a partir de la respuesta del backend (ProblemDetail). */
export function mensajeDeError(error) {
  return error.response?.data?.detail ?? 'No pude comunicarme con el servidor. Intenta nuevamente.'
}

/** Igual que mensajeDeError, pero para respuestas pedidas como Blob (por ejemplo, un PDF). */
export async function mensajeDeErrorBlob(error) {
  const datos = error.response?.data
  if (datos instanceof Blob) {
    try {
      return JSON.parse(await datos.text()).detail ?? mensajeDeError(error)
    } catch {
      return mensajeDeError(error)
    }
  }
  return mensajeDeError(error)
}

export const getHealth = () => api.get('/health').then((r) => r.data)

/** Envía un mensaje al chatbot. Devuelve { sessionId, respuesta, opciones, productos, resumen, estado, accion }. */
export const enviarMensaje = (sessionId, mensaje) =>
  api.post('/chat', { sessionId, mensaje }).then((r) => r.data)

export const getProductos = () => api.get('/productos').then((r) => r.data)

export const simularCredito = (codigo, monto, plazo) =>
  api.get(`/productos/${codigo}/simulacion`, { params: { monto, plazo } }).then((r) => r.data)

export const login = (rut, password) => api.post('/auth/login', { rut, password }).then((r) => r.data)

export const registrar = (datos) => api.post('/auth/registro', datos).then((r) => r.data)

/** Datos personales del cliente con sesión iniciada. Devuelve null si aún no los ha registrado. */
export const getDatosPersonales = () =>
  api
    .get('/clientes/me/datos')
    .then((r) => r.data)
    .catch((e) => {
      if (e.response?.status === 404) return null
      throw e
    })

export const guardarDatosPersonales = (datos) => api.put('/clientes/me/datos', datos).then((r) => r.data)

/** PDF del contrato (borrador o firmado) como Blob. */
export const getContratoPdf = (folio) =>
  api.get(`/contratos/${folio}/pdf`, { responseType: 'blob' }).then((r) => r.data)

export const firmarContrato = (folio, firmaImagen, aceptaCondiciones) =>
  api.post(`/contratos/${folio}/firma`, { firmaImagen, aceptaCondiciones }).then((r) => r.data)

/** Verificación pública de un PDF: { valido, mensaje, folio, producto, titular, firmadoEn, hashSha256 }. */
export const verificarContrato = (archivo) => {
  const datos = new FormData()
  datos.append('archivo', archivo)
  return api.post('/contratos/verificar', datos, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data)
}

export default api
