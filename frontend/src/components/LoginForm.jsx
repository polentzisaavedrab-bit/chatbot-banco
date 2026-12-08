import { useState } from 'react'
import { useAuth } from '../context/AuthContext'
import { mensajeDeError } from '../services/api'
import { formatearRut, rutValido } from '../utils/rut'

/** Formulario para iniciar sesión o crear una cuenta, mostrado dentro del chat. */
export default function LoginForm({ onExito }) {
  const { login, registrar } = useAuth()
  const [modo, setModo] = useState('login')
  const [datos, setDatos] = useState({ rut: '', nombre: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)

  const cambiar = (campo) => (e) => setDatos((d) => ({ ...d, [campo]: e.target.value }))

  async function enviar(e) {
    e.preventDefault()
    setError('')
    if (!rutValido(datos.rut)) {
      setError('El RUT no es válido. Revisa el dígito verificador.')
      return
    }
    setEnviando(true)
    try {
      if (modo === 'login') await login(datos.rut, datos.password)
      else await registrar(datos)
      onExito?.()
    } catch (err) {
      setError(mensajeDeError(err))
      setEnviando(false)
    }
  }

  const esRegistro = modo === 'registro'
  return (
    <form className="login-form" onSubmit={enviar} noValidate>
      <div className="login-tabs" role="tablist">
        <button type="button" role="tab" aria-selected={!esRegistro} onClick={() => setModo('login')}>
          Iniciar sesión
        </button>
        <button type="button" role="tab" aria-selected={esRegistro} onClick={() => setModo('registro')}>
          Crear cuenta
        </button>
      </div>

      <label>
        RUT
        <input
          value={datos.rut}
          onChange={cambiar('rut')}
          onBlur={() => setDatos((d) => ({ ...d, rut: formatearRut(d.rut) }))}
          placeholder="12.345.678-5"
          autoComplete="username"
          required
        />
      </label>
      {esRegistro && (
        <>
          <label>
            Nombre completo
            <input value={datos.nombre} onChange={cambiar('nombre')} autoComplete="name" required />
          </label>
          <label>
            Correo electrónico
            <input type="email" value={datos.email} onChange={cambiar('email')} autoComplete="email" required />
          </label>
        </>
      )}
      <label>
        Contraseña
        <input
          type="password"
          value={datos.password}
          onChange={cambiar('password')}
          autoComplete={esRegistro ? 'new-password' : 'current-password'}
          required
        />
      </label>
      {esRegistro && <small>Mínimo 8 caracteres, con letras y números.</small>}

      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
      <button type="submit" disabled={enviando}>
        {enviando ? 'Verificando…' : esRegistro ? 'Crear cuenta' : 'Ingresar'}
      </button>
    </form>
  )
}
