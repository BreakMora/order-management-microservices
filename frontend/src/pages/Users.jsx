import { useState } from 'react'
import { api } from '../api.js'
import { Alert, Badge, Confirm, useFlash, useLoad } from '../ui.jsx'

export default function Users({ session }) {
  const { data, error, loading, reload } = useLoad(() => api('/users'))
  const [del, setDel] = useState(null)
  const flash = useFlash()
  async function deactivate(u) {
    setDel(null)
    try { await api(`/users/${u.id}/deactivate`, { method: 'PATCH' }); flash.ok(`Usuario ${u.name} desactivado.`); reload() } catch (e) { flash.fail(e) }
  }
  return (
    <section>
      <h2>Usuarios</h2>
      <Alert>{error}</Alert>
      {flash.node}
      {loading && <p className="muted">Cargando…</p>}
      {data && !data.length && <p className="muted">No hay usuarios.</p>}
      {data?.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>#</th><th>Nombre</th>{data.some((u) => u.username) && <th>Usuario</th>}<th>Correo</th><th>Teléfono</th><th>Estado</th><th></th></tr></thead>
            <tbody>
              {data.map((u) => {
                const active = u.active !== false
                return (
                  <tr key={u.id} className={active ? '' : 'dim'}>
                    <td data-l="#">{u.id}</td><td data-l="Nombre">{u.name}</td>{data.some((x) => x.username) && <td data-l="Usuario">{u.username || '-'}</td>}<td data-l="Correo">{u.email}</td><td data-l="Teléfono">{u.phone || '-'}</td>
                    <td data-l="Estado"><Badge value={active ? 'ACTIVO' : 'INACTIVO'} /></td>
                    <td className="actions">{active && String(u.id) !== String(session.id) && <button className="btn danger small" onClick={() => setDel(u)}>Desactivar</button>}</td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
      {del && <Confirm text={`¿Desactivar a ${del.name}? También se desactivan sus credenciales.`} onYes={() => deactivate(del)} onNo={() => setDel(null)} />}
    </section>
  )
}
