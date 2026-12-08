import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as api from '../services/api'
import { iniciarSesionDePrueba, renderizar } from '../test/utilidades'
import FormularioDatos from './FormularioDatos'

vi.mock('../services/api', () => ({
  getDatosPersonales: vi.fn(),
  guardarDatosPersonales: vi.fn(),
  setToken: vi.fn(),
  onSesionExpirada: vi.fn(),
  mensajeDeError: (e) => e.response?.data?.detail ?? 'Error',
}))

const guardados = {
  fechaNacimiento: '1990-05-20',
  telefono: '+56 9 1234 5678',
  direccion: 'Av. Siempre Viva 742',
  comuna: 'Providencia',
  region: 'Metropolitana de Santiago',
  ocupacion: 'Ingeniera',
  ingresoMensual: 1500000,
}

describe('FormularioDatos', () => {
  let usuario
  beforeEach(() => {
    usuario = userEvent.setup()
    iniciarSesionDePrueba()
  })

  it('muestra el titular y marca los campos obligatorios', async () => {
    api.getDatosPersonales.mockResolvedValue(null)
    renderizar(<FormularioDatos />)
    expect(await screen.findByText(/RUT 11\.111\.111-1/)).toBeInTheDocument()
    await usuario.click(screen.getByRole('button', { name: 'Guardar y continuar' }))
    expect(screen.getByText('Ingresa tu dirección.')).toBeInTheDocument()
    expect(screen.getByText('Debes aceptar para continuar.')).toBeInTheDocument()
    expect(api.guardarDatosPersonales).not.toHaveBeenCalled()
  })

  it('carga los datos guardados y exige volver a aceptar', async () => {
    api.getDatosPersonales.mockResolvedValue(guardados)
    api.guardarDatosPersonales.mockResolvedValue({})
    const onEnviado = vi.fn()
    renderizar(<FormularioDatos onEnviado={onEnviado} />)
    expect(await screen.findByLabelText('Dirección')).toHaveValue('Av. Siempre Viva 742')
    expect(screen.getByText('$1.500.000')).toBeInTheDocument()

    await usuario.click(screen.getByRole('checkbox'))
    await usuario.click(screen.getByRole('button', { name: 'Guardar y continuar' }))
    expect(api.guardarDatosPersonales).toHaveBeenCalledWith(
      expect.objectContaining({ ingresoMensual: 1500000, aceptaTratamientoDatos: true }),
    )
    expect(onEnviado).toHaveBeenCalled()
  })

  it('valida el celular chileno', async () => {
    api.getDatosPersonales.mockResolvedValue({ ...guardados, telefono: '12345' })
    renderizar(<FormularioDatos />)
    await screen.findByLabelText('Dirección')
    await usuario.click(screen.getByRole('checkbox'))
    await usuario.click(screen.getByRole('button', { name: 'Guardar y continuar' }))
    expect(screen.getByText('Ejemplo: +56 9 1234 5678')).toBeInTheDocument()
    expect(api.guardarDatosPersonales).not.toHaveBeenCalled()
  })

  it('muestra los errores que devuelve el backend', async () => {
    api.getDatosPersonales.mockResolvedValue(guardados)
    api.guardarDatosPersonales.mockRejectedValue({
      response: { data: { detail: 'Debes ser mayor de 18 años para contratar productos.' } },
    })
    renderizar(<FormularioDatos />)
    await screen.findByLabelText('Dirección')
    await usuario.click(screen.getByRole('checkbox'))
    await usuario.click(screen.getByRole('button', { name: 'Guardar y continuar' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('mayor de 18 años')
  })
})
