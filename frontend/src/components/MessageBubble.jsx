import ContratoFirmado from './ContratoFirmado'
import FirmaContrato from './FirmaContrato'
import FormularioDatos from './FormularioDatos'
import LoginForm from './LoginForm'
import ProductCard from './ProductCard'
import ResumenCard from './ResumenCard'

/**
 * Un mensaje del chat. Los del bot pueden traer tarjetas de productos, un resumen o una acción.
 * Los formularios solo se muestran en el último mensaje del bot (`activo`).
 */
export default function MessageBubble({ mensaje, activo, onVerProducto, onContratarProducto, onAutenticado, onDatosEnviados, onFirmado }) {
  const esBot = mensaje.autor === 'bot'
  return (
    <div className={`mensaje ${esBot ? 'mensaje-bot' : 'mensaje-usuario'}`}>
      <div className={`burbuja ${mensaje.error ? 'burbuja-error' : ''}`}>{mensaje.texto}</div>
      {mensaje.productos?.length > 0 && (
        <div className="productos">
          {mensaje.productos.map((p) => (
            <ProductCard key={p.codigo} producto={p} onVer={onVerProducto} onContratar={onContratarProducto} />
          ))}
        </div>
      )}
      {mensaje.resumen && <ResumenCard resumen={mensaje.resumen} />}
      {activo && mensaje.accion === 'LOGIN' && <LoginForm onExito={onAutenticado} />}
      {activo && mensaje.accion === 'FORMULARIO_DATOS' && <FormularioDatos onEnviado={onDatosEnviados} />}
      {activo && mensaje.accion === 'FIRMA' && <FirmaContrato folio={mensaje.folioContrato} onFirmado={onFirmado} />}
      {mensaje.accion === 'CONTRATO_FIRMADO' && <ContratoFirmado folio={mensaje.folioContrato} />}
    </div>
  )
}
