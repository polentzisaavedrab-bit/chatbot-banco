import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as api from '../services/api'
import { renderizar } from '../test/utilidades'
import LoginForm from './LoginForm'

vi.mock('../services/api', () => ({
  login: vi.fn(),
  registrar: vi.fn(),
  setToken: vi.fn(),
  onSesionExpirada: vi.fn(),
  mensajeDeError: (e) => e.response?.data?.detail ?? 'Error',
}))

const sesion = { token: 't', expiraEn: new Date(Date.now() + 60_000).toISOString(), usuario: { nombre: 'Ana' } }

describe('LoginForm', () => {
  let usuario
  beforeEach(() => {
    usuario = userEvent.setup()
  })

  it('valida el RUT antes de llamar al backend', async () => {
    renderizar(<LoginForm />)
    await usuario.type(screen.getByLabelText('RUT'), '12.345.678-9')
    await usuario.type(screen.getByLabelText('Contraseña'), 'Clave1234')
    await usuario.click(screen.getByRole('button', { name: 'Ingresar' }))
    expect(screen.getByRole('alert')).toHaveTextContent('El RUT no es válido')
    expect(api.login).not.toHaveBeenCalled()
  })

  it('formatea el RUT al salir del campo', async () => {
    renderizar(<LoginForm />)
    const rut = screen.getByLabelText('RUT')
    await usuario.type(rut, '123456785')
    await usuario.tab()
    expect(rut).toHaveValue('12.345.678-5')
  })

  it('inicia sesión y avisa al chat', async () => {
    api.login.mockResolvedValue(sesion)
    const onExito = vi.fn()
    renderizar(<LoginForm onExito={onExito} />)
    await usuario.type(screen.getByLabelText('RUT'), '11.111.111-1')
    await usuario.type(screen.getByLabelText('Contraseña'), 'Clave1234')
    await usuario.click(screen.getByRole('button', { name: 'Ingresar' }))
    expect(api.login).toHaveBeenCalledWith('11.111.111-1', 'Clave1234')
    expect(api.setToken).toHaveBeenCalledWith('t')
    expect(onExito).toHaveBeenCalled()
  })

  it('muestra el error del backend', async () => {
    api.login.mockRejectedValue({ response: { data: { detail: 'RUT o contraseña incorrectos' } } })
    renderizar(<LoginForm />)
    await usuario.type(screen.getByLabelText('RUT'), '11.111.111-1')
    await usuario.type(screen.getByLabelText('Contraseña'), 'Mala1234')
    await usuario.click(screen.getByRole('button', { name: 'Ingresar' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('RUT o contraseña incorrectos')
  })

  it('permite crear una cuenta', async () => {
    api.registrar.mockResolvedValue(sesion)
    renderizar(<LoginForm />)
    await usuario.click(screen.getByRole('tab', { name: 'Crear cuenta' }))
    await usuario.type(screen.getByLabelText('RUT'), '12.345.678-5')
    await usuario.type(screen.getByLabelText('Nombre completo'), 'Ana Pérez')
    await usuario.type(screen.getByLabelText('Correo electrónico'), 'ana@correo.cl')
    await usuario.type(screen.getByLabelText('Contraseña'), 'Segura123')
    await usuario.click(screen.getByRole('button', { name: 'Crear cuenta' }))
    expect(api.registrar).toHaveBeenCalledWith({
      rut: '12.345.678-5',
      nombre: 'Ana Pérez',
      email: 'ana@correo.cl',
      password: 'Segura123',
    })
  })
})
