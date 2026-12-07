import { useState } from 'react'
import { api } from '../api.js'
import Icon, { Brand } from '../Icon.jsx'
import { Alert, useBusy } from '../ui.jsx'

const POINTS = [
  ['tag', 'Catálogo de productos', 'Consulta precios y arma tu pedido con varios productos.'],
  ['truck', 'Seguimiento del pedido', 'Sigue cada estado, desde la creación hasta la entrega.'],
  ['mail', 'Avisos por correo', 'Recibe una notificación con cada cambio de estado.'],
]

export default function Auth({ onLogin, notice }) {
  const [mode, setMode] = useState('login')
  const [f, setF] = useState({ username: '', password: '', name: '', email: '', phone: '' })
  const [err, setErr] = useState('')
  const [okMsg, setOkMsg] = useState('')
  const [busy, run] = useBusy()
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value })

  const submit = (e) => { e.preventDefault(); run(doSubmit) }
  async function doSubmit() {
    setErr(''); setOkMsg('')
    try {
      if (mode === 'login') {
        const r = await api('/auth/login', { method: 'POST', body: { username: f.username, password: f.password } })
        onLogin(r.accessToken, r.role)
      } else {
        const body = { username: f.username, password: f.password, name: f.name, email: f.email }
        if (f.phone.trim()) body.phone = f.phone.trim()
        await api('/auth/register', { method: 'POST', body })
        setOkMsg('Cuenta creada. Ya puedes iniciar sesión.')
        setMode('login'); setF({ ...f, password: '' })
      }
    } catch (e2) { setErr(e2.message) }
  }

  return (
    <div className="auth-page">
      <aside className="auth-brand">
        <Brand light />
        <h1>Gestión de pedidos, simple y en un solo lugar.</h1>
        <p>Plataforma de microservicios para administrar productos, pedidos y notificaciones.</p>
        <ul>
          {POINTS.map(([icon, t, d]) => (
            <li key={t}><span className="pt-ico"><Icon name={icon} size={18} /></span><div><strong>{t}</strong><span>{d}</span></div></li>
          ))}
        </ul>
      </aside>
      <div className="auth-wrap">
        <form className="card auth" onSubmit={submit}>
          <h2>{mode === 'login' ? 'Iniciar sesión' : 'Crear cuenta'}</h2>
          <p className="muted">{mode === 'login' ? 'Ingresa con tu usuario y contraseña.' : 'Completa tus datos para registrarte.'}</p>
          {notice && <Alert kind="info">{notice}</Alert>}
          <Alert kind="success">{okMsg}</Alert>
          <Alert>{err}</Alert>
          <label>Usuario<input value={f.username} onChange={set('username')} required autoComplete="username" /></label>
          <label>Contraseña<input type="password" value={f.password} onChange={set('password')} required autoComplete={mode === 'login' ? 'current-password' : 'new-password'} /></label>
          {mode === 'register' && (
            <>
              <label>Nombre<input value={f.name} onChange={set('name')} required /></label>
              <label>Correo<input type="email" value={f.email} onChange={set('email')} required /></label>
              <label>Teléfono (opcional)<input value={f.phone} onChange={set('phone')} maxLength={30} /></label>
            </>
          )}
          <button className="btn primary block" disabled={busy}>{busy ? 'Enviando…' : mode === 'login' ? 'Entrar' : 'Registrarme'}</button>
          <button type="button" className="link" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setErr(''); setOkMsg('') }}>
            {mode === 'login' ? '¿No tienes cuenta? Regístrate' : '¿Ya tienes cuenta? Inicia sesión'}
          </button>
        </form>
      </div>
    </div>
  )
}
