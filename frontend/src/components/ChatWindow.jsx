import { useEffect, useRef, useState } from 'react'
import { enviarMensaje } from '../services/api'
import { obtenerSessionId } from '../utils/formato'
import MessageBubble from './MessageBubble'
import ProgresoVenta from './ProgresoVenta'
import QuickReplies from './QuickReplies'
import TypingIndicator from './TypingIndicator'

/** Los mensajes se guardan en la pestaña para no perderlos al recargar o ir a otra página. */
const CLAVE_MENSAJES = 'chatMensajes'
const CLAVE_ESTADO = 'chatEstado'

function mensajesGuardados() {
  try {
    return JSON.parse(sessionStorage.getItem(CLAVE_MENSAJES)) ?? []
  } catch {
    return []
  }
}

let siguienteId = Math.max(0, ...mensajesGuardados().map((m) => m.id))
const nuevoId = () => ++siguienteId

/** Ventana de conversación con el chatbot. */
export default function ChatWindow() {
  const [mensajes, setMensajes] = useState(mensajesGuardados)
  const [texto, setTexto] = useState('')
  const [cargando, setCargando] = useState(false)
  const [estado, setEstado] = useState(() => sessionStorage.getItem(CLAVE_ESTADO) ?? 'INICIO')
  const sessionId = useRef(obtenerSessionId())
  const saludoEnviado = useRef(false)
  const finRef = useRef(null)

  const agregar = (mensaje) => setMensajes((prev) => [...prev, { id: nuevoId(), ...mensaje }])

  /** Envía el texto al backend. Si `mostrar` es falso, no se muestra la burbuja del usuario. */
  async function enviar(contenido, mostrar = true) {
    const limpio = contenido.trim()
    if (!limpio || cargando) return
    if (mostrar) agregar({ autor: 'usuario', texto: limpio })
    setTexto('')
    setCargando(true)
    try {
      const r = await enviarMensaje(sessionId.current, limpio)
      setEstado(r.estado)
      agregar({
        autor: 'bot',
        texto: r.respuesta,
        opciones: r.opciones,
        productos: r.productos,
        resumen: r.resumen,
        accion: r.accion,
        folioContrato: r.folioContrato,
      })
    } catch {
      agregar({
        autor: 'bot',
        texto: 'No pude comunicarme con el servidor. Intenta nuevamente en unos segundos.',
        error: true,
      })
    } finally {
      setCargando(false)
    }
  }

  useEffect(() => {
    sessionStorage.setItem(CLAVE_MENSAJES, JSON.stringify(mensajes))
    sessionStorage.setItem(CLAVE_ESTADO, estado)
  }, [mensajes, estado])

  // Saludo inicial (el ref evita que se envíe dos veces en modo desarrollo)
  useEffect(() => {
    if (saludoEnviado.current || mensajes.length > 0) return
    saludoEnviado.current = true
    enviar('Hola', false)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  // Mantener visible el último mensaje
  useEffect(() => {
    finRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [mensajes, cargando])

  const ultimoBot = [...mensajes].reverse().find((m) => m.autor === 'bot')

  return (
    <section className="chat">
      <ProgresoVenta estado={estado} />
      <div className="chat-mensajes" aria-live="polite">
        {mensajes.map((m) => (
          <MessageBubble
            key={m.id}
            mensaje={m}
            activo={m === ultimoBot && !cargando}
            onAutenticado={() => enviar('Ya inicié sesión')}
            onDatosEnviados={() => enviar('Ya completé mis datos')}
            onFirmado={() => enviar('Ya firmé el contrato')}
            onVerProducto={(p) => enviar(`Información sobre ${p.nombre}`)}
            onContratarProducto={(p) => enviar(`Contratar ${p.nombre}`)}
          />
        ))}
        {cargando && <TypingIndicator />}
        <div ref={finRef} />
      </div>

      {!cargando && <QuickReplies opciones={ultimoBot?.opciones} onElegir={enviar} />}

      <form
        className="chat-entrada"
        onSubmit={(e) => {
          e.preventDefault()
          enviar(texto)
        }}
      >
        <input
          value={texto}
          onChange={(e) => setTexto(e.target.value)}
          placeholder="Escribe tu pregunta…"
          maxLength={500}
          aria-label="Mensaje"
          autoFocus
        />
        <button type="submit" disabled={cargando || !texto.trim()}>
          Enviar
        </button>
      </form>
    </section>
  )
}
