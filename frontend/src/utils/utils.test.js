import { describe, expect, it } from 'vitest'
import { formatoPesos } from './formato'
import { formatearRut, rutValido } from './rut'

describe('RUT', () => {
  it.each([
    ['11.111.111-1', true],
    ['12345678-5', true],
    ['7.775.735-k', true],
    ['12.345.678-9', false],
    ['123', false],
    ['', false],
  ])('rutValido(%s) = %s', (rut, esperado) => {
    expect(rutValido(rut)).toBe(esperado)
  })

  it('formatea con puntos y guion', () => {
    expect(formatearRut('123456785')).toBe('12.345.678-5')
    expect(formatearRut('7775735k')).toBe('7.775.735-K')
    expect(formatearRut('1')).toBe('1')
  })
})

describe('formatoPesos', () => {
  it('usa el formato chileno sin decimales', () => {
    expect(formatoPesos(1500000)).toBe('$1.500.000')
    expect(formatoPesos(null)).toBe('')
  })
})
