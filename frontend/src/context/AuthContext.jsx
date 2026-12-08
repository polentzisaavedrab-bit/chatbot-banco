import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import * as api from '../services/api'

const AuthContext = createContext(null)
const CLAVE = 'sesion'

/** Lee la sesión guardada si todavía no expira. */
function sesionGuardada() {
  try {
    const s = JSON.parse(sessionStorage.getItem(CLAVE))
    if (s && new Date(s.expiraEn) > new Date()) {
      api.setToken(s.token)
      return s
    }
  } catch {
    /* sesión corrupta: se ignora */
  }
  sessionStorage.removeItem(CLAVE)
  return null
}

/**
 * Guarda la sesión del cliente (token JWT y datos básicos).
 * Se usa sessionStorage: la sesión se borra al cerrar la pestaña.
 */
export function AuthProvider({ children }) {
  const [sesion, setSesion] = useState(sesionGuardada)

  const guardar = useCallback((datos) => {
    api.setToken(datos.token) // antes de cualquier otra petición
    sessionStorage.setItem(CLAVE, JSON.stringify(datos))
    setSesion(datos)
  }, [])

  const logout = useCallback(() => {
    api.setToken(null)
    sessionStorage.removeItem(CLAVE)
    setSesion(null)
  }, [])

  const login = useCallback(async (rut, password) => guardar(await api.login(rut, password)), [guardar])
  const registrar = useCallback(async (datos) => guardar(await api.registrar(datos)), [guardar])

  // Cerrar sesión cuando el token expira o el backend lo rechaza
  useEffect(() => {
    api.onSesionExpirada(logout)
    if (!sesion) return
    const ms = new Date(sesion.expiraEn) - new Date()
    const t = setTimeout(logout, Math.max(ms, 0))
    return () => clearTimeout(t)
  }, [sesion, logout])

  const valor = useMemo(
    () => ({ usuario: sesion?.usuario ?? null, autenticado: !!sesion, login, registrar, logout }),
    [sesion, login, registrar, logout],
  )
  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  return useContext(AuthContext)
}
