/** Utilidades de RUT chileno (misma lógica que el backend, para avisar errores antes de enviar). */

const limpiar = (rut) => rut.replace(/[^0-9kK]/g, '').toUpperCase()

/** "123456785" -> "12.345.678-5" */
export function formatearRut(rut) {
  const l = limpiar(rut)
  if (l.length < 2) return l
  const cuerpo = l.slice(0, -1).replace(/\B(?=(\d{3})+(?!\d))/g, '.')
  return `${cuerpo}-${l.slice(-1)}`
}

/** Valida el dígito verificador con el algoritmo módulo 11. */
export function rutValido(rut) {
  const l = limpiar(rut)
  if (!/^\d{7,8}[0-9K]$/.test(l)) return false
  let suma = 0
  let factor = 2
  for (let i = l.length - 2; i >= 0; i--) {
    suma += Number(l[i]) * factor
    factor = factor === 7 ? 2 : factor + 1
  }
  const resto = 11 - (suma % 11)
  const dv = resto === 11 ? '0' : resto === 10 ? 'K' : String(resto)
  return dv === l.slice(-1)
}
