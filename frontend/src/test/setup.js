import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach, vi } from 'vitest'

afterEach(() => {
  cleanup()
  sessionStorage.clear()
  vi.clearAllMocks()
})

// jsdom no implementa estas APIs del navegador: se simulan lo justo para las pruebas
Element.prototype.scrollIntoView = vi.fn()
HTMLCanvasElement.prototype.setPointerCapture = vi.fn()
HTMLCanvasElement.prototype.getContext = vi.fn(() => ({
  scale: vi.fn(),
  beginPath: vi.fn(),
  moveTo: vi.fn(),
  lineTo: vi.fn(),
  stroke: vi.fn(),
  clearRect: vi.fn(),
}))
HTMLCanvasElement.prototype.toDataURL = vi.fn(() => 'data:image/png;base64,FIRMA')
