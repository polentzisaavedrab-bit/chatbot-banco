const clp = new Intl.NumberFormat('es-CL', { style: 'currency', currency: 'CLP', maximumFractionDigits: 0 })

/** Formatea un número como pesos chilenos: 1500000 -> "$1.500.000". */
export const formatoPesos = (valor) => (valor == null ? '' : clp.format(valor))

/** Id de conversación que se mantiene mientras la pestaña esté abierta. */
export function obtenerSessionId() {
  let id = sessionStorage.getItem('chatSessionId')
  if (!id) {
    id = crypto.randomUUID()
    sessionStorage.setItem('chatSessionId', id)
  }
  return id
}
