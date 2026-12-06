import { useState } from 'react'
import { api } from '../api.js'
import { Alert, useBusy } from '../ui.jsx'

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
    <div className="auth-wrap">
      <form className="card auth" onSubmit={submit}>
        <h1>📦 Sistema de Pedidos</h1>
        <h2>{mode === 'login' ? 'Iniciar sesión' : 'Crear cuenta'}</h2>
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
        <button className="btn primary" disabled={busy}>{busy ? 'Enviando…' : mode === 'login' ? 'Entrar' : 'Registrarme'}</button>
        <button type="button" className="link" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setErr(''); setOkMsg('') }}>
          {mode === 'login' ? '¿No tienes cuenta? Regístrate' : '¿Ya tienes cuenta? Inicia sesión'}
        </button>
      </form>
    </div>
  )
}
