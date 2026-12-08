import { useEffect, useState } from 'react'
import { getHealth } from '../services/api'

/** Muestra si el frontend logra comunicarse con el backend. */
export default function BackendStatus() {
  const [estado, setEstado] = useState('verificando')

  useEffect(() => {
    getHealth()
      .then((data) => setEstado(data.status === 'OK' ? 'conectado' : 'error'))
      .catch(() => setEstado('error'))
  }, [])

  const texto = {
    verificando: 'Verificando conexión…',
    conectado: 'Backend conectado',
    error: 'Sin conexión con el backend',
  }[estado]

  return <span className={`status status-${estado}`}>{texto}</span>
}
