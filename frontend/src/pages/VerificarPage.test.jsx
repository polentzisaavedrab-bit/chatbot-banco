import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import * as api from '../services/api'
import { renderizar } from '../test/utilidades'
import VerificarPage from './VerificarPage'

vi.mock('../services/api', () => ({
  verificarContrato: vi.fn(),
  setToken: vi.fn(),
  onSesionExpirada: vi.fn(),
  mensajeDeError: () => 'Error',
}))

const pdf = () => new File(['%PDF-1.6'], 'contrato.pdf', { type: 'application/pdf' })
const entrada = (container) => container.querySelector('input[type=file]')

describe('VerificarPage', () => {
  it('muestra los datos de un contrato auténtico', async () => {
    api.verificarContrato.mockResolvedValue({
      valido: true,
      mensaje: 'Documento auténtico: firmado y sin modificaciones.',
      folio: 'abc-123',
      producto: 'Crédito de Consumo',
      titular: 'Ana P.',
      firmadoEn: '2026-12-07T15:30:00Z',
      hashSha256: 'f'.repeat(64),
    })
    const { container } = renderizar(<VerificarPage />)
    await userEvent.upload(entrada(container), pdf())
    expect(await screen.findByText('✔ Contrato auténtico')).toBeInTheDocument()
    expect(screen.getByText('Crédito de Consumo')).toBeInTheDocument()
    expect(screen.getByText('Ana P.')).toBeInTheDocument()
  })

  it('avisa si el documento fue modificado', async () => {
    api.verificarContrato.mockResolvedValue({
      valido: false,
      mensaje: 'El documento no corresponde a ningún contrato firmado por el banco, o fue modificado.',
      hashSha256: '0'.repeat(64),
    })
    const { container } = renderizar(<VerificarPage />)
    await userEvent.upload(entrada(container), pdf())
    expect(await screen.findByText('✖ No se pudo verificar')).toBeInTheDocument()
    expect(screen.queryByText('Folio')).not.toBeInTheDocument()
  })

  it('rechaza archivos que no son PDF sin llamar al backend', async () => {
    const { container } = renderizar(<VerificarPage />)
    await userEvent.upload(entrada(container), new File(['x'], 'foto.png', { type: 'image/png' }), {
      applyAccept: false,
    })
    expect(screen.getByRole('alert')).toHaveTextContent('Selecciona un archivo PDF.')
    expect(api.verificarContrato).not.toHaveBeenCalled()
  })
})
