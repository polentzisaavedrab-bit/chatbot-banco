import { forwardRef, useEffect, useImperativeHandle, useRef, useState } from 'react'

/**
 * Recuadro para dibujar la firma con mouse, dedo o lápiz (Pointer Events).
 * Con la ref se puede pedir la imagen: `ref.current.imagen()` devuelve un PNG en base64 o null si está vacío.
 */
const PadFirma = forwardRef(function PadFirma({ onCambio, deshabilitado }, ref) {
  const canvasRef = useRef(null)
  const dibujando = useRef(false)
  const ultimo = useRef(null)
  const [vacio, setVacio] = useState(true)

  // Ajusta la resolución del lienzo a la pantalla para que el trazo no se vea borroso
  useEffect(() => {
    const canvas = canvasRef.current
    const escala = window.devicePixelRatio || 1
    canvas.width = canvas.offsetWidth * escala
    canvas.height = canvas.offsetHeight * escala
    const ctx = canvas.getContext('2d')
    ctx.scale(escala, escala)
    ctx.lineWidth = 2.2
    ctx.lineCap = 'round'
    ctx.lineJoin = 'round'
    ctx.strokeStyle = '#0b1f4d'
  }, [])

  const punto = (e) => {
    const r = canvasRef.current.getBoundingClientRect()
    return { x: e.clientX - r.left, y: e.clientY - r.top }
  }

  function empezar(e) {
    if (deshabilitado) return
    e.preventDefault()
    canvasRef.current.setPointerCapture(e.pointerId)
    dibujando.current = true
    ultimo.current = punto(e)
  }

  function mover(e) {
    if (!dibujando.current) return
    const p = punto(e)
    const ctx = canvasRef.current.getContext('2d')
    ctx.beginPath()
    ctx.moveTo(ultimo.current.x, ultimo.current.y)
    ctx.lineTo(p.x, p.y)
    ctx.stroke()
    ultimo.current = p
    if (vacio) {
      setVacio(false)
      onCambio?.(false)
    }
  }

  function terminar() {
    dibujando.current = false
  }

  function limpiar() {
    const canvas = canvasRef.current
    canvas.getContext('2d').clearRect(0, 0, canvas.width, canvas.height)
    setVacio(true)
    onCambio?.(true)
  }

  useImperativeHandle(ref, () => ({
    imagen: () => (vacio ? null : canvasRef.current.toDataURL('image/png')),
    limpiar,
  }))

  return (
    <div className="pad-firma">
      <canvas
        ref={canvasRef}
        onPointerDown={empezar}
        onPointerMove={mover}
        onPointerUp={terminar}
        onPointerCancel={terminar}
        role="img"
        aria-label="Recuadro para dibujar tu firma"
      />
      {vacio && <span className="pad-ayuda">Dibuja tu firma aquí</span>}
      {!vacio && !deshabilitado && (
        <button type="button" className="pad-limpiar" onClick={limpiar}>
          Limpiar
        </button>
      )}
    </div>
  )
})

export default PadFirma
