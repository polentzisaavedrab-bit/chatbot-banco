/** Botones de respuesta rápida sugeridos por el chatbot. */
export default function QuickReplies({ opciones, onElegir, deshabilitado }) {
  if (!opciones?.length) return null
  return (
    <div className="respuestas-rapidas">
      {opciones.map((op) => (
        <button key={op} type="button" onClick={() => onElegir(op)} disabled={deshabilitado}>
          {op}
        </button>
      ))}
    </div>
  )
}
