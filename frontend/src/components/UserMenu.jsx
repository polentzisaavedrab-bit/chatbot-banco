import { useAuth } from '../context/AuthContext'

/** Nombre del cliente y botón para cerrar sesión (en el encabezado). */
export default function UserMenu() {
  const { usuario, logout } = useAuth()
  if (!usuario) return null
  return (
    <div className="user-menu">
      <span>{usuario.nombre}</span>
      <button type="button" onClick={logout}>
        Cerrar sesión
      </button>
    </div>
  )
}
