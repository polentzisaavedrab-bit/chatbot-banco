import { getContratoPdf } from '../services/api'

/**
 * Abre el PDF del contrato en una pestaña nueva.
 * La pestaña se abre antes de la descarga para que el navegador no la bloquee como ventana emergente.
 */
export async function abrirContrato(folio) {
  const ventana = window.open('', '_blank')
  try {
    const pdf = await getContratoPdf(folio)
    if (!ventana) {
      // El navegador bloqueó la pestaña nueva: se descarga para no salir del chat
      guardar(pdf, folio)
      return
    }
    const url = URL.createObjectURL(pdf)
    ventana.location.href = url
    setTimeout(() => URL.revokeObjectURL(url), 60_000)
  } catch (e) {
    ventana?.close()
    throw e
  }
}

/** Descarga el PDF del contrato con un nombre de archivo legible. */
export async function descargarContrato(folio) {
  guardar(await getContratoPdf(folio), folio)
}

function guardar(pdf, folio) {
  const url = URL.createObjectURL(pdf)
  const enlace = document.createElement('a')
  enlace.href = url
  enlace.download = `contrato-${folio.slice(0, 8)}.pdf`
  enlace.click()
  setTimeout(() => URL.revokeObjectURL(url), 10_000)
}
