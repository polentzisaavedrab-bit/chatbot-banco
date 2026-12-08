/** Animación de "el asistente está escribiendo". */
export default function TypingIndicator() {
  return (
    <div className="mensaje mensaje-bot" aria-label="El asistente está escribiendo">
      <div className="burbuja escribiendo">
        <span />
        <span />
        <span />
      </div>
    </div>
  )
}
