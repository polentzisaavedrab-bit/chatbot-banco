import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import ProgresoVenta from './ProgresoVenta'

describe('ProgresoVenta', () => {
  it('no se muestra fuera de una venta', () => {
    const { container } = render(<ProgresoVenta estado="INICIO" />)
    expect(container).toBeEmptyDOMElement()
  })

  it('marca los pasos hechos y el actual', () => {
    render(<ProgresoVenta estado="DATOS_PERSONALES" />)
    expect(screen.getByText('Datos')).toHaveAttribute('aria-current', 'step')
    expect(screen.getByText('Identificación')).toHaveClass('hecho')
    expect(screen.getByText('Firma')).not.toHaveClass('hecho')
  })

  it('al finalizar todos los pasos quedan hechos', () => {
    render(<ProgresoVenta estado="FINALIZADO" />)
    expect(screen.getByText('Firma')).toHaveClass('hecho')
  })
})
