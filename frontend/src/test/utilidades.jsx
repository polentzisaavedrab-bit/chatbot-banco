import { render } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { AuthProvider } from '../context/AuthContext'

/** Sesión de prueba con un token falso que vence en una hora. */
export function iniciarSesionDePrueba(usuario = { rut: '11111111-1', nombre: 'Cliente Demo', email: 'demo@test.cl' }) {
  const expiraEn = new Date(Date.now() + 3_600_000).toISOString()
  sessionStorage.setItem('sesion', JSON.stringify({ token: 'token-de-prueba', expiraEn, usuario }))
}

/** Renderiza con los mismos proveedores que la aplicación (sesión y rutas). */
export function renderizar(ui) {
  return render(
    <AuthProvider>
      <MemoryRouter>{ui}</MemoryRouter>
    </AuthProvider>,
  )
}
