const PASOS = [
  { estado: 'SELECCION_PRODUCTO', nombre: 'Producto' },
  { estado: 'SIMULACION', nombre: 'Simulación' },
  { estado: 'CONFIRMACION', nombre: 'Confirmación' },
  { estado: 'AUTENTICACION', nombre: 'Identificación' },
  { estado: 'DATOS_PERSONALES', nombre: 'Datos' },
  { estado: 'RESUMEN_CONTRATO', nombre: 'Contrato' },
  { estado: 'FIRMA', nombre: 'Firma' },
]

/** Barra que muestra en qué paso de la contratación va el cliente. */
export default function ProgresoVenta({ estado }) {
  const actual = PASOS.findIndex((p) => p.estado === estado)
  if (actual < 0 && estado !== 'FINALIZADO') return null
  const indice = estado === 'FINALIZADO' ? PASOS.length : actual

  return (
    <ol className="progreso" aria-label="Progreso de la contratación">
      {PASOS.map((p, i) => (
        <li
          key={p.estado}
          className={i < indice ? 'hecho' : i === indice ? 'actual' : ''}
          aria-current={i === indice ? 'step' : undefined}
        >
          {p.nombre}
        </li>
      ))}
    </ol>
  )
}
