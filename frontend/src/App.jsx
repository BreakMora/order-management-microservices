import { useEffect, useState } from 'react'
import { clearToken, getToken, parseJwt, setToken, setUnauthorizedHandler } from './api.js'
import Auth from './pages/Auth.jsx'
import Catalog from './pages/Catalog.jsx'
import NewOrder from './pages/NewOrder.jsx'
import Orders from './pages/Orders.jsx'
import Profile from './pages/Profile.jsx'
import Products from './pages/Products.jsx'
import Users from './pages/Users.jsx'
import Notifications from './pages/Notifications.jsx'

const readSession = (role) => {
  const t = getToken()
  if (!t) return null
  const c = parseJwt(t)
  return { id: c.sub, role: role || c.role }
}

const TABS = {
  USER: [
    ['catalog', 'Catálogo', Catalog],
    ['new', 'Nuevo pedido', NewOrder],
    ['orders', 'Mis pedidos', Orders],
    ['profile', 'Mi perfil', Profile],
  ],
  ADMIN: [
    ['products', 'Productos', Products],
    ['orders', 'Pedidos', Orders],
    ['users', 'Usuarios', Users],
    ['notifications', 'Notificaciones', Notifications],
  ],
}

export default function App() {
  const [session, setSession] = useState(() => readSession())
  const [tab, setTab] = useState(null)
  const [notice, setNotice] = useState('')

  useEffect(() => {
    setUnauthorizedHandler(() => { setSession(null); setNotice('Tu sesión expiró. Inicia sesión de nuevo.') })
  }, [])

  const login = (accessToken, role) => {
    setToken(accessToken); setNotice(''); setSession(readSession(role)); setTab(null)
  }
  const logout = () => { clearToken(); setSession(null); setNotice('') }

  if (!session) return <Auth onLogin={login} notice={notice} />

  const tabs = TABS[session.role] || TABS.USER
  const current = tabs.find((t) => t[0] === tab) || tabs[0]
  const Page = current[2]

  return (
    <>
      <header className="nav">
        <strong className="brand">📦 Pedidos</strong>
        <nav>
          {tabs.map(([k, label]) => (
            <button key={k} className={current[0] === k ? 'tab active' : 'tab'} onClick={() => setTab(k)}>{label}</button>
          ))}
        </nav>
        <span className="who">{session.role}</span>
        <button className="btn ghost small" onClick={logout}>Salir</button>
      </header>
      <main className="container">
        <Page key={current[0]} session={session} go={setTab} />
      </main>
    </>
  )
}
