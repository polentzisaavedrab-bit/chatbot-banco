import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { mensajeDeErrorBlob } from '../services/api'
import { descargarContrato } from '../utils/archivos'

/** Tarjeta con el contrato ya firmado: descarga del PDF y enlace para verificarlo. */
export default function ContratoFirmado({ folio }) {
  const { autenticado } = useAuth()
  const [error, setError] = useState('')
  const [descargando, setDescargando] = useState(false)

  async function descargar() {
    setError('')
    setDescargando(true)
    try {
      await descargarContrato(folio)
    } catch (e) {
      setError(await mensajeDeErrorBlob(e))
    } finally {
      setDescargando(false)
    }
  }

  return (
    <div className="contrato-firmado">
      <h3>✔ Contrato firmado</h3>
      <p>Folio: {folio}</p>
      <div className="acciones">
        {autenticado ? (
          <button type="button" className="boton-secundario" onClick={descargar} disabled={descargando}>
            {descargando ? 'Descargando…' : 'Descargar PDF firmado'}
          </button>
        ) : (
          <p>Inicia sesión para descargar el contrato.</p>
        )}
        <Link to="/verificar">Verificar autenticidad</Link>
      </div>
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
    </div>
  )
}
