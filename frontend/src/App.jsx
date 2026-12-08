import { BrowserRouter, Navigate, NavLink, Route, Routes } from 'react-router-dom'
import BackendStatus from './components/BackendStatus'
import UserMenu from './components/UserMenu'
import { AuthProvider } from './context/AuthContext'
import ChatPage from './pages/ChatPage'
import VerificarPage from './pages/VerificarPage'

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <header className="app-header">
          <h1>Banco TAIN · Chatbot</h1>
          <nav className="app-nav">
            <NavLink to="/" end>
              Asistente
            </NavLink>
            <NavLink to="/verificar">Verificar contrato</NavLink>
          </nav>
          <div className="header-derecha">
            <UserMenu />
            <BackendStatus />
          </div>
        </header>
        <main className="app-main">
          <Routes>
            <Route path="/" element={<ChatPage />} />
            <Route path="/verificar" element={<VerificarPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </main>
      </BrowserRouter>
    </AuthProvider>
  )
}
