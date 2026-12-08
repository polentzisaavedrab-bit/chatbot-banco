import { useEffect, useState } from 'react'
import { useAuth } from '../context/AuthContext'
import { getDatosPersonales, guardarDatosPersonales, mensajeDeError } from '../services/api'
import { formatoPesos } from '../utils/formato'
import { REGIONES } from '../utils/regiones'
import { formatearRut } from '../utils/rut'

const VACIO = {
  fechaNacimiento: '',
  telefono: '',
  direccion: '',
  comuna: '',
  region: '',
  ocupacion: '',
  ingresoMensual: '',
  aceptaTratamientoDatos: false,
}

/** Fecha máxima del selector (hoy), calculada al cargar el módulo. */
const HOY = new Date().toISOString().slice(0, 10)

const CELULAR = /^(\+?56)?\s*9[\s-]*\d{4}[\s-]*\d{4}$/

/** Revisión en el navegador; el backend vuelve a validar todo. */
function validar(d) {
  const errores = {}
  if (!d.fechaNacimiento) errores.fechaNacimiento = 'Ingresa tu fecha de nacimiento.'
  if (!CELULAR.test(d.telefono.trim())) errores.telefono = 'Ejemplo: +56 9 1234 5678'
  if (!d.direccion.trim()) errores.direccion = 'Ingresa tu dirección.'
  if (!d.comuna.trim()) errores.comuna = 'Ingresa tu comuna.'
  if (!d.region) errores.region = 'Selecciona tu región.'
  if (!d.ocupacion.trim()) errores.ocupacion = 'Ingresa tu ocupación.'
  if (d.ingresoMensual === '') errores.ingresoMensual = 'Ingresa tu ingreso mensual.'
  if (!d.aceptaTratamientoDatos) errores.aceptaTratamientoDatos = 'Debes aceptar para continuar.'
  return errores
}

/**
 * Formulario de datos personales para el contrato, mostrado dentro del chat.
 * Si el cliente ya los registró antes, aparecen completados para que los confirme o corrija.
 */
export default function FormularioDatos({ onEnviado }) {
  const { usuario } = useAuth()
  const [datos, setDatos] = useState(VACIO)
  const [errores, setErrores] = useState({})
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(true)
  const [enviando, setEnviando] = useState(false)

  useEffect(() => {
    let vigente = true
    getDatosPersonales()
      .then((d) => {
        if (vigente && d) {
          setDatos({
            fechaNacimiento: d.fechaNacimiento,
            telefono: d.telefono,
            direccion: d.direccion,
            comuna: d.comuna,
            region: d.region,
            ocupacion: d.ocupacion,
            ingresoMensual: String(d.ingresoMensual),
            aceptaTratamientoDatos: false,
          })
        }
      })
      .catch((e) => vigente && setError(mensajeDeError(e)))
      .finally(() => vigente && setCargando(false))
    return () => {
      vigente = false
    }
  }, [])

  const cambiar = (campo) => (e) => {
    const valor = e.target.type === 'checkbox' ? e.target.checked : e.target.value
    setDatos((d) => ({ ...d, [campo]: valor }))
    setErrores((er) => ({ ...er, [campo]: undefined }))
  }

  async function enviar(e) {
    e.preventDefault()
    setError('')
    const encontrados = validar(datos)
    setErrores(encontrados)
    if (Object.keys(encontrados).length > 0) return
    setEnviando(true)
    try {
      await guardarDatosPersonales({ ...datos, ingresoMensual: Number(datos.ingresoMensual) })
      onEnviado?.()
    } catch (err) {
      setErrores(err.response?.data?.errores ?? {})
      setError(mensajeDeError(err))
      setEnviando(false)
    }
  }

  if (cargando) return <div className="login-form datos-form">Cargando tus datos…</div>

  const campo = (nombre) => ({
    value: datos[nombre],
    onChange: cambiar(nombre),
    'aria-invalid': errores[nombre] ? true : undefined,
  })
  const mensaje = (nombre) => errores[nombre] && <span className="campo-error">{errores[nombre]}</span>

  return (
    <form className="login-form datos-form" onSubmit={enviar} noValidate>
      {usuario && (
        <p className="datos-titular">
          Titular: <strong>{usuario.nombre}</strong> · RUT {formatearRut(usuario.rut)}
        </p>
      )}
      <fieldset disabled={enviando}>
        <label>
          Fecha de nacimiento
          <input type="date" max={HOY} {...campo('fechaNacimiento')} />
          {mensaje('fechaNacimiento')}
        </label>
        <label>
          Celular
          <input type="tel" placeholder="+56 9 1234 5678" autoComplete="tel" {...campo('telefono')} />
          {mensaje('telefono')}
        </label>
        <label className="ancho">
          Dirección
          <input placeholder="Calle, número, depto." autoComplete="street-address" maxLength={150} {...campo('direccion')} />
          {mensaje('direccion')}
        </label>
        <label>
          Comuna
          <input maxLength={60} {...campo('comuna')} />
          {mensaje('comuna')}
        </label>
        <label>
          Región
          <select {...campo('region')}>
            <option value="">Selecciona…</option>
            {REGIONES.map((r) => (
              <option key={r} value={r}>
                {r}
              </option>
            ))}
          </select>
          {mensaje('region')}
        </label>
        <label>
          Ocupación
          <input maxLength={80} autoComplete="organization-title" {...campo('ocupacion')} />
          {mensaje('ocupacion')}
        </label>
        <label>
          Ingreso mensual líquido
          <input type="number" min="0" step="1000" inputMode="numeric" placeholder="800000" {...campo('ingresoMensual')} />
          {datos.ingresoMensual !== '' && !errores.ingresoMensual && <small>{formatoPesos(Number(datos.ingresoMensual))}</small>}
          {mensaje('ingresoMensual')}
        </label>
        <label className="ancho consentimiento">
          <input
            type="checkbox"
            checked={datos.aceptaTratamientoDatos}
            onChange={cambiar('aceptaTratamientoDatos')}
            aria-invalid={errores.aceptaTratamientoDatos ? true : undefined}
          />
          <span>
            Autorizo al banco a tratar mis datos personales para evaluar y formalizar esta contratación, según la Ley
            19.628. Se guardan cifrados.
            {mensaje('aceptaTratamientoDatos')}
          </span>
        </label>
      </fieldset>

      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
      <button type="submit" disabled={enviando}>
        {enviando ? 'Guardando…' : 'Guardar y continuar'}
      </button>
    </form>
  )
}
