import { formatoPesos } from '../utils/formato'

const ETIQUETA_TIPO = { CREDITO: 'Crédito', TARJETA: 'Tarjeta', CUENTA: 'Cuenta', INVERSION: 'Inversión' }

/** Tarjeta con el resumen de un producto financiero. */
export default function ProductCard({ producto, onVer, onContratar }) {
  const p = producto
  return (
    <article className="producto-card">
      <span className="producto-tipo">{ETIQUETA_TIPO[p.tipo] ?? p.tipo}</span>
      <h3>{p.nombre}</h3>
      <p>{p.descripcion}</p>
      <dl>
        {p.tasaAnual != null && (
          <>
            <dt>{p.tipo === 'INVERSION' ? 'Rentabilidad' : 'Tasa'}</dt>
            <dd>{String(p.tasaAnual).replace('.', ',')}% anual</dd>
          </>
        )}
        {p.montoMinimo != null && (
          <>
            <dt>{p.tipo === 'TARJETA' ? 'Cupo' : 'Monto'}</dt>
            <dd>
              {formatoPesos(p.montoMinimo)} – {formatoPesos(p.montoMaximo)}
            </dd>
          </>
        )}
        {p.plazoMinimoMeses != null && (
          <>
            <dt>Plazo</dt>
            <dd>
              {p.plazoMinimoMeses} a {p.plazoMaximoMeses} meses
            </dd>
          </>
        )}
        <dt>Mantención</dt>
        <dd>{p.costoMantencion ? `${formatoPesos(p.costoMantencion)} al mes` : 'Sin costo'}</dd>
      </dl>
      <div className="producto-acciones">
        {onVer && (
          <button type="button" className="secundario" onClick={() => onVer(p)}>
            Ver detalles
          </button>
        )}
        {onContratar && (
          <button type="button" onClick={() => onContratar(p)}>
            Contratar
          </button>
        )}
      </div>
    </article>
  )
}
