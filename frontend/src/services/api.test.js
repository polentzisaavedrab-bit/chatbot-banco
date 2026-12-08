import { afterEach, describe, expect, it, vi } from 'vitest'
import api, { enviarMensaje, mensajeDeError, mensajeDeErrorBlob, onSesionExpirada, setToken } from './api'

/** Reemplaza la red: cada petición la responde esta función. */
function responder(fn) {
  api.defaults.adapter = async (config) => {
    const { status = 200, data = {} } = fn(config)
    const respuesta = { data, status, statusText: '', headers: {}, config }
    if (status >= 400) {
      const error = new Error(`HTTP ${status}`)
      error.response = respuesta
      error.config = config
      throw error
    }
    return respuesta
  }
}

describe('cliente HTTP', () => {
  afterEach(() => setToken(null))

  it('envía el token en cada petición si hay sesión', async () => {
    let cabecera
    responder((config) => {
      cabecera = config.headers.Authorization
      return { data: { respuesta: 'ok' } }
    })
    await enviarMensaje('s', 'Hola')
    expect(cabecera).toBeUndefined()

    setToken('abc')
    await enviarMensaje('s', 'Hola')
    expect(cabecera).toBe('Bearer abc')
  })

  it('un 401 con token cierra la sesión; sin token no', async () => {
    const expirada = vi.fn()
    onSesionExpirada(expirada)
    responder(() => ({ status: 401 }))

    await expect(enviarMensaje('s', 'Hola')).rejects.toThrow()
    expect(expirada).not.toHaveBeenCalled()

    setToken('vencido')
    await expect(enviarMensaje('s', 'Hola')).rejects.toThrow()
    expect(expirada).toHaveBeenCalledOnce()
  })

  it('obtiene el mensaje de error del ProblemDetail', async () => {
    expect(mensajeDeError({ response: { data: { detail: 'Monto inválido' } } })).toBe('Monto inválido')
    expect(mensajeDeError(new Error('red'))).toMatch(/No pude comunicarme/)
    const blob = new Blob([JSON.stringify({ detail: 'Contrato no encontrado.' })])
    expect(await mensajeDeErrorBlob({ response: { data: blob } })).toBe('Contrato no encontrado.')
    expect(await mensajeDeErrorBlob({ response: { data: new Blob(['no json']) } })).toMatch(/No pude comunicarme/)
  })
})
