import { fireEvent, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import * as api from '../services/api'
import { iniciarSesionDePrueba, renderizar } from '../test/utilidades'
import FirmaContrato from './FirmaContrato'

vi.mock('../services/api', () => ({
  firmarContrato: vi.fn(),
  getContratoPdf: vi.fn(),
  setToken: vi.fn(),
  onSesionExpirada: vi.fn(),
  mensajeDeError: (e) => e.response?.data?.detail ?? 'Error',
  mensajeDeErrorBlob: async () => 'Error',
}))

function dibujarFirma() {
  const lienzo = screen.getByRole('img', { name: 'Recuadro para dibujar tu firma' })
  fireEvent.pointerDown(lienzo, { clientX: 10, clientY: 10, pointerId: 1 })
  fireEvent.pointerMove(lienzo, { clientX: 80, clientY: 40, pointerId: 1 })
  fireEvent.pointerUp(lienzo, { pointerId: 1 })
}

describe('FirmaContrato', () => {
  it('solo permite firmar con firma dibujada y condiciones aceptadas', async () => {
    iniciarSesionDePrueba()
    api.firmarContrato.mockResolvedValue({ estado: 'FIRMADO' })
    const onFirmado = vi.fn()
    const usuario = userEvent.setup()
    renderizar(<FirmaContrato folio="abc-123" onFirmado={onFirmado} />)

    const firmar = screen.getByRole('button', { name: 'Firmar contrato' })
    expect(firmar).toBeDisabled()

    dibujarFirma()
    expect(screen.getByRole('button', { name: 'Limpiar' })).toBeInTheDocument()
    expect(firmar).toBeDisabled()

    await usuario.click(screen.getByRole('checkbox'))
    expect(firmar).toBeEnabled()
    await usuario.click(firmar)

    expect(api.firmarContrato).toHaveBeenCalledWith('abc-123', 'data:image/png;base64,FIRMA', true)
    expect(onFirmado).toHaveBeenCalled()
  })

  it('limpiar borra la firma', async () => {
    iniciarSesionDePrueba()
    const usuario = userEvent.setup()
    renderizar(<FirmaContrato folio="abc-123" />)
    dibujarFirma()
    await usuario.click(screen.getByRole('button', { name: 'Limpiar' }))
    expect(screen.getByText('Dibuja tu firma aquí')).toBeInTheDocument()
  })

  it('muestra el error si la firma es rechazada', async () => {
    iniciarSesionDePrueba()
    api.firmarContrato.mockRejectedValue({ response: { data: { detail: 'Este contrato ya está firmado.' } } })
    const usuario = userEvent.setup()
    renderizar(<FirmaContrato folio="abc-123" />)
    dibujarFirma()
    await usuario.click(screen.getByRole('checkbox'))
    await usuario.click(screen.getByRole('button', { name: 'Firmar contrato' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Este contrato ya está firmado.')
  })
})
