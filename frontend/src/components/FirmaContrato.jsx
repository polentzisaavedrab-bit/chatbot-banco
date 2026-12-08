import { useRef, useState } from 'react'
import { firmarContrato, mensajeDeError, mensajeDeErrorBlob } from '../services/api'
import { abrirContrato } from '../utils/archivos'
import PadFirma from './PadFirma'

/** Paso de firma: ver el contrato en PDF, aceptar sus condiciones y dibujar la firma. */
export default function FirmaContrato({ folio, onFirmado }) {
  const padRef = useRef(null)
  const [vacio, setVacio] = useState(true)
  const [acepta, setAcepta] = useState(false)
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [abriendo, setAbriendo] = useState(false)

  async function verContrato() {
    setError('')
    setAbriendo(true)
    try {
      await abrirContrato(folio)
    } catch (e) {
      setError(await mensajeDeErrorBlob(e))
    } finally {
      setAbriendo(false)
    }
  }

  async function firmar(e) {
    e.preventDefault()
    setError('')
    const imagen = padRef.current.imagen()
    if (!imagen) {
      setError('Dibuja tu firma en el recuadro.')
      return
    }
    if (!acepta) {
      setError('Debes declarar que leíste y aceptas el contrato.')
      return
    }
    setEnviando(true)
    try {
      await firmarContrato(folio, imagen, acepta)
      onFirmado?.()
    } catch (err) {
      setError(mensajeDeError(err))
      setEnviando(false)
    }
  }

  return (
    <form className="login-form firma-contrato" onSubmit={firmar} noValidate>
      <button type="button" className="boton-secundario" onClick={verContrato} disabled={abriendo}>
        {abriendo ? 'Generando PDF…' : '📄 Ver contrato (PDF)'}
      </button>
      <PadFirma ref={padRef} onCambio={setVacio} deshabilitado={enviando} />
      <label className="consentimiento">
        <span>
          <input type="checkbox" checked={acepta} onChange={(e) => setAcepta(e.target.checked)} disabled={enviando} />{' '}
          Leí el contrato y acepto sus condiciones. Entiendo que esta firma electrónica tiene la misma validez que mi
          firma manuscrita (Ley 19.799).
        </span>
      </label>
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
      <button type="submit" disabled={enviando || vacio || !acepta}>
        {enviando ? 'Firmando…' : 'Firmar contrato'}
      </button>
    </form>
  )
}
