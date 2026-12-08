import { useRef, useState } from 'react'
import { mensajeDeError, verificarContrato } from '../services/api'

const fechaHora = new Intl.DateTimeFormat('es-CL', { dateStyle: 'long', timeStyle: 'medium', timeZone: 'America/Santiago' })

/**
 * Página pública para comprobar un contrato: se sube el PDF, el backend calcula su hash SHA-256,
 * lo busca entre los contratos firmados y valida la firma RSA del banco.
 */
export default function VerificarPage() {
  const inputRef = useRef(null)
  const [arrastrando, setArrastrando] = useState(false)
  const [archivo, setArchivo] = useState(null)
  const [resultado, setResultado] = useState(null)
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)

  async function verificar(seleccionado) {
    if (!seleccionado) return
    setArchivo(seleccionado)
    setResultado(null)
    setError('')
    if (seleccionado.type && seleccionado.type !== 'application/pdf') {
      setError('Selecciona un archivo PDF.')
      return
    }
    setCargando(true)
    try {
      setResultado(await verificarContrato(seleccionado))
    } catch (e) {
      setError(mensajeDeError(e))
    } finally {
      setCargando(false)
    }
  }

  return (
    <section className="verificar">
      <h2>Verificar un contrato</h2>
      <p>
        Sube el PDF de un contrato firmado en Banco TAIN. Comprobaremos que lo emitió el banco y que no fue modificado
        (ni siquiera una coma). El archivo no se guarda.
      </p>

      <div
        className={`zona-archivo ${arrastrando ? 'activa' : ''}`}
        role="button"
        tabIndex={0}
        onClick={() => inputRef.current.click()}
        onKeyDown={(e) => (e.key === 'Enter' || e.key === ' ') && inputRef.current.click()}
        onDragOver={(e) => {
          e.preventDefault()
          setArrastrando(true)
        }}
        onDragLeave={() => setArrastrando(false)}
        onDrop={(e) => {
          e.preventDefault()
          setArrastrando(false)
          verificar(e.dataTransfer.files[0])
        }}
      >
        {cargando ? 'Verificando…' : archivo ? archivo.name : 'Arrastra el PDF aquí o haz clic para elegirlo'}
        <input
          ref={inputRef}
          type="file"
          accept="application/pdf"
          hidden
          onChange={(e) => {
            verificar(e.target.files[0])
            e.target.value = ''
          }}
        />
      </div>

      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}

      {resultado && (
        <div className={`resultado ${resultado.valido ? 'valido' : 'invalido'}`} role="status">
          <h3>{resultado.valido ? '✔ Contrato auténtico' : '✖ No se pudo verificar'}</h3>
          <p>{resultado.mensaje}</p>
          <dl>
            {resultado.valido && (
              <>
                <dt>Folio</dt>
                <dd>{resultado.folio}</dd>
                <dt>Producto</dt>
                <dd>{resultado.producto}</dd>
                <dt>Titular</dt>
                <dd>{resultado.titular}</dd>
                <dt>Firmado</dt>
                <dd>{fechaHora.format(new Date(resultado.firmadoEn))}</dd>
              </>
            )}
            <dt>SHA-256</dt>
            <dd>
              <code>{resultado.hashSha256}</code>
            </dd>
          </dl>
        </div>
      )}
    </section>
  )
}
