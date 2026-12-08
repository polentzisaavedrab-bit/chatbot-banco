import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import * as api from '../services/api'
import { iniciarSesionDePrueba, renderizar } from '../test/utilidades'
import MessageBubble from './MessageBubble'
import UserMenu from './UserMenu'

vi.mock('../services/api', () => ({
  getContratoPdf: vi.fn(),
  getDatosPersonales: vi.fn(() => Promise.resolve(null)),
  setToken: vi.fn(),
  onSesionExpirada: vi.fn(),
  mensajeDeError: () => 'Error',
  mensajeDeErrorBlob: async () => 'Error',
}))

const credito = {
  codigo: 'credito-consumo',
  nombre: 'Crédito de Consumo',
  tipo: 'CREDITO',
  descripcion: 'Dinero para lo que necesites',
  tasaAnual: 18.5,
  montoMinimo: 500000,
  montoMaximo: 30000000,
  plazoMinimoMeses: 6,
  plazoMaximoMeses: 60,
  costoMantencion: 0,
}

describe('MessageBubble', () => {
  it('muestra tarjetas de productos con sus acciones', async () => {
    const onVer = vi.fn()
    const onContratar = vi.fn()
    const usuario = userEvent.setup()
    renderizar(
      <MessageBubble
        mensaje={{ autor: 'bot', texto: 'Nuestros productos', productos: [credito] }}
        onVerProducto={onVer}
        onContratarProducto={onContratar}
      />,
    )
    expect(screen.getByText('18,5% anual')).toBeInTheDocument()
    expect(screen.getByText('$500.000 – $30.000.000')).toBeInTheDocument()
    expect(screen.getByText('Sin costo')).toBeInTheDocument()
    await usuario.click(screen.getByRole('button', { name: 'Ver detalles' }))
    await usuario.click(screen.getByRole('button', { name: 'Contratar' }))
    expect(onVer).toHaveBeenCalledWith(credito)
    expect(onContratar).toHaveBeenCalledWith(credito)
  })

  it('muestra el resumen de la solicitud', () => {
    renderizar(
      <MessageBubble
        mensaje={{
          autor: 'bot',
          texto: 'Resumen',
          resumen: { titulo: 'Crédito de Consumo', lineas: [{ etiqueta: 'Cuota mensual', valor: '$100.332' }] },
        }}
      />,
    )
    expect(screen.getByRole('heading', { name: 'Crédito de Consumo' })).toBeInTheDocument()
    expect(screen.getByRole('cell', { name: '$100.332' })).toBeInTheDocument()
  })

  it('los formularios solo aparecen en el mensaje activo', () => {
    const mensaje = { autor: 'bot', texto: 'Inicia sesión', accion: 'LOGIN' }
    const { unmount } = renderizar(<MessageBubble mensaje={mensaje} activo={false} />)
    expect(screen.queryByRole('button', { name: 'Ingresar' })).not.toBeInTheDocument()
    unmount()
    renderizar(<MessageBubble mensaje={mensaje} activo />)
    expect(screen.getByRole('button', { name: 'Ingresar' })).toBeInTheDocument()
  })

  it('el contrato firmado se puede descargar solo con sesión', () => {
    const mensaje = { autor: 'bot', texto: 'Listo', accion: 'CONTRATO_FIRMADO', folioContrato: 'abc-123' }
    renderizar(<MessageBubble mensaje={mensaje} />)
    expect(screen.getByText('Folio: abc-123')).toBeInTheDocument()
    expect(screen.getByText('Inicia sesión para descargar el contrato.')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Verificar autenticidad' })).toHaveAttribute('href', '/verificar')
  })

  it('descarga el PDF firmado', async () => {
    iniciarSesionDePrueba()
    api.getContratoPdf.mockResolvedValue(new Blob(['%PDF'], { type: 'application/pdf' }))
    URL.createObjectURL = vi.fn(() => 'blob:contrato')
    URL.revokeObjectURL = vi.fn()
    const clic = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    renderizar(<MessageBubble mensaje={{ autor: 'bot', texto: 'Listo', accion: 'CONTRATO_FIRMADO', folioContrato: 'abc-123' }} />)
    await userEvent.click(screen.getByRole('button', { name: 'Descargar PDF firmado' }))
    expect(api.getContratoPdf).toHaveBeenCalledWith('abc-123')
    expect(clic).toHaveBeenCalled()
  })
})

describe('UserMenu', () => {
  it('muestra el nombre y cierra la sesión', async () => {
    iniciarSesionDePrueba()
    renderizar(<UserMenu />)
    expect(screen.getByText('Cliente Demo')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Cerrar sesión' }))
    expect(screen.queryByText('Cliente Demo')).not.toBeInTheDocument()
    expect(sessionStorage.getItem('sesion')).toBeNull()
    expect(api.setToken).toHaveBeenLastCalledWith(null)
  })
})
