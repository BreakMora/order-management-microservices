import { useEffect, useState } from 'react'
import { clearToken, getToken, parseJwt, setToken, setUnauthorizedHandler } from './api.js'
import { CartPanel, CartProvider, useCart } from './cart.jsx'
import Icon, { Brand } from './Icon.jsx'
import { ToastProvider } from './ui.jsx'
import Auth from './pages/Auth.jsx'
import Catalog from './pages/Catalog.jsx'
import Home from './pages/Home.jsx'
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
    ['catalog', 'Catálogo', 'tag', Catalog],
    ['orders', 'Mis pedidos', 'list', Orders],
    ['profile', 'Mi perfil', 'user', Profile],
  ],
  ADMIN: [
    ['home', 'Inicio', 'home', Home],
    ['products', 'Productos', 'tag', Products],
    ['orders', 'Pedidos', 'list', Orders],
    ['users', 'Usuarios', 'users', Users],
    ['notifications', 'Notificaciones', 'bell', Notifications],
  ],
}

function CartButton() {
  const cart = useCart()
  return (
    <button className="cart-btn" onClick={() => cart.setOpen(true)} aria-label={`Abrir pedido (${cart.count} productos)`}>
      <Icon name="cart" size={20} />
      {cart.count > 0 && <span className="cart-count">{cart.count}</span>}
    </button>
  )
}

function Drawer({ go }) {
  const cart = useCart()
  useEffect(() => {
    if (!cart.open) return undefined
    const h = (e) => e.key === 'Escape' && cart.setOpen(false)
    window.addEventListener('keydown', h)
    return () => window.removeEventListener('keydown', h)
  }, [cart])
  if (!cart.open) return null
  return (
    <div className="drawer-bg" onClick={() => cart.setOpen(false)}>
      <div className="drawer" onClick={(e) => e.stopPropagation()}>
        <button className="x drawer-close" aria-label="Cerrar" onClick={() => cart.setOpen(false)}><Icon name="x" size={18} /></button>
        <CartPanel go={go} />
      </div>
    </div>
  )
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
  const logout = () => { clearToken(); try { sessionStorage.removeItem('cart') } catch { /* nada */ } setSession(null); setNotice('') }

  if (!session) return <ToastProvider><Auth onLogin={login} notice={notice} /></ToastProvider>

  const isUser = session.role !== 'ADMIN'
  const tabs = TABS[isUser ? 'USER' : 'ADMIN']
  const current = tabs.find((t) => t[0] === tab) || tabs[0]
  const Page = current[3]

  return (
    <ToastProvider>
      <CartProvider key={session.id}>
        <header className="nav">
          <Brand />
          <nav>
            {tabs.map(([k, label, icon]) => (
              <button key={k} className={current[0] === k ? 'tab active' : 'tab'} onClick={() => setTab(k)}>
                <Icon name={icon} size={16} /> <span>{label}</span>
              </button>
            ))}
          </nav>
          <span className="who">{isUser ? 'Cliente' : 'Administrador'}</span>
          {isUser && <CartButton />}
          <button className="btn ghost small" onClick={logout}><Icon name="logout" size={15} /> Salir</button>
        </header>
        <main className="container">
          <Page key={current[0]} session={session} go={setTab} />
        </main>
        {isUser && <Drawer go={setTab} />}
      </CartProvider>
    </ToastProvider>
  )
}
