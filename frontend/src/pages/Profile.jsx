import { useEffect, useState } from 'react'
import { api } from '../api.js'
import { Alert, useBusy, useFlash, useLoad } from '../ui.jsx'

export default function Profile({ session }) {
  const { data, error, loading } = useLoad(() => api(`/users/${session.id}`), [session.id])
  const [f, setF] = useState({ name: '', email: '', phone: '' })
  const [busy, run] = useBusy()
  const flash = useFlash()
  useEffect(() => { if (data) setF({ name: data.name || '', email: data.email || '', phone: data.phone || '' }) }, [data])
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value })

  const save = (e) => { e.preventDefault(); run(doSave) }
  async function doSave() {
    flash.clear()
    try {
      await api(`/users/${session.id}`, { method: 'PUT', body: { name: f.name, email: f.email, phone: f.phone.trim() || null } })
      flash.ok('Perfil actualizado.')
    } catch (e2) { flash.fail(e2) }
  }
  return (
    <section>
      <h2>Mi perfil</h2>
      <Alert>{error}</Alert>
      {loading && <p className="muted">Cargando…</p>}
      {data && (
        <form className="card form" onSubmit={save}>
          {flash.node}
          <label>Nombre<input value={f.name} onChange={set('name')} required /></label>
          <label>Correo<input type="email" value={f.email} onChange={set('email')} required /></label>
          <label>Teléfono<input value={f.phone} onChange={set('phone')} maxLength={30} /></label>
          <button className="btn primary" disabled={busy}>{busy ? 'Guardando…' : 'Guardar cambios'}</button>
        </form>
      )}
    </section>
  )
}
