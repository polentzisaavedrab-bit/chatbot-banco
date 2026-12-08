import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import * as api from '../services/api'
import { renderizar } from '../test/utilidades'
import ChatWindow from './ChatWindow'

vi.mock('../services/api', () => ({
  enviarMensaje: vi.fn(),
  setToken: vi.fn(),
  onSesionExpirada: vi.fn(),
}))

const respuesta = (texto, extra = {}) => ({ sessionId: 's', respuesta: texto, opciones: [], estado: 'INICIO', ...extra })

describe('ChatWindow', () => {
  it('saluda al abrir sin mostrar el mensaje del cliente', async () => {
    api.enviarMensaje.mockResolvedValue(respuesta('¡Hola! Soy el asistente', { opciones: ['Ver productos'] }))
    renderizar(<ChatWindow />)
    expect(await screen.findByText('¡Hola! Soy el asistente')).toBeInTheDocument()
    expect(api.enviarMensaje).toHaveBeenCalledWith(expect.any(String), 'Hola')
    expect(screen.queryByText('Hola')).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Ver productos' })).toBeInTheDocument()
  })

  it('envía lo que escribe el cliente y muestra el progreso de la venta', async () => {
    api.enviarMensaje
      .mockResolvedValueOnce(respuesta('Bienvenido'))
      .mockResolvedValueOnce(respuesta('¿En cuántos meses?', { estado: 'SIMULACION' }))
    const usuario = userEvent.setup()
    renderizar(<ChatWindow />)
    await screen.findByText('Bienvenido')

    await usuario.type(screen.getByLabelText('Mensaje'), 'Quiero un crédito de 2 millones{Enter}')
    expect(screen.getByText('Quiero un crédito de 2 millones')).toBeInTheDocument()
    expect(await screen.findByText('¿En cuántos meses?')).toBeInTheDocument()
    expect(screen.getByText('Simulación')).toHaveAttribute('aria-current', 'step')
  })

  it('las respuestas rápidas se envían como mensajes', async () => {
    api.enviarMensaje
      .mockResolvedValueOnce(respuesta('Hola', { opciones: ['Ver productos'] }))
      .mockResolvedValueOnce(respuesta('Estos son nuestros productos'))
    const usuario = userEvent.setup()
    renderizar(<ChatWindow />)
    await usuario.click(await screen.findByRole('button', { name: 'Ver productos' }))
    expect(api.enviarMensaje).toHaveBeenLastCalledWith(expect.any(String), 'Ver productos')
    expect(await screen.findByText('Estos son nuestros productos')).toBeInTheDocument()
  })

  it('avisa si el servidor no responde', async () => {
    api.enviarMensaje.mockRejectedValue(new Error('sin conexión'))
    renderizar(<ChatWindow />)
    expect(await screen.findByText(/No pude comunicarme con el servidor/)).toBeInTheDocument()
  })

  it('recupera la conversación guardada en la pestaña', async () => {
    sessionStorage.setItem('chatMensajes', JSON.stringify([{ id: 1, autor: 'bot', texto: 'Mensaje anterior' }]))
    renderizar(<ChatWindow />)
    expect(screen.getByText('Mensaje anterior')).toBeInTheDocument()
    expect(api.enviarMensaje).not.toHaveBeenCalled()
  })
})
