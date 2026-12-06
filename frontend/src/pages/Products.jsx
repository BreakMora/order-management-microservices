import { useState } from 'react'
import { api, money } from '../api.js'
import { Alert, Badge, Confirm, useFlash, useLoad } from '../ui.jsx'

const EMPTY = { name: '', description: '', price: '' }

export default function Products() {
  const [all, setAll] = useState(true)
  const { data, error, loading, reload } = useLoad(() => api(all ? '/products?all=true' : '/products'), [all])
  const [form, setForm] = useState(null)
  const [del, setDel] = useState(null)
  const [busy, setBusy] = useState(false)
  const flash = useFlash()
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  async function save(e) {
    e.preventDefault(); flash.clear(); setBusy(true)
    const body = { name: form.name, description: form.description, price: Number(form.price) }
    try {
      if (form.id) await api(`/products/${form.id}`, { method: 'PUT', body })
      else await api('/products', { method: 'POST', body })
      flash.ok(form.id ? 'Producto actualizado.' : 'Producto creado.')
      setForm(null); reload()
    } catch (e2) { flash.fail(e2) } finally { setBusy(false) }
  }
  async function deactivate(p) {
    setDel(null)
    try { await api(`/products/${p.id}/deactivate`, { method: 'PATCH' }); flash.ok(`"${p.name}" desactivado.`); reload() } catch (e) { flash.fail(e) }
  }

  return (
    <section>
      <div className="row between">
        <h2>Productos</h2>
        <div className="row">
          <label className="check"><input type="checkbox" checked={all} onChange={(e) => setAll(e.target.checked)} /> Ver inactivos</label>
          <button className="btn primary" onClick={() => setForm({ ...EMPTY })}>+ Nuevo producto</button>
        </div>
      </div>
      <Alert>{error}</Alert>
      {flash.node}
      {loading && <p className="muted">Cargando…</p>}
      {data && !data.length && <p className="muted">No hay productos.</p>}
      {data?.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>#</th><th>Nombre</th><th>Descripción</th><th>Precio</th><th>Estado</th><th></th></tr></thead>
            <tbody>
              {data.map((p) => {
                const active = p.active !== false
                return (
                  <tr key={p.id} className={active ? '' : 'dim'}>
                    <td data-l="#">{p.id}</td><td data-l="Nombre">{p.name}</td><td data-l="Descripción">{p.description}</td>
                    <td data-l="Precio">{money(p.price)}</td>
                    <td data-l="Estado"><Badge value={active ? 'ACTIVO' : 'INACTIVO'} /></td>
                    <td className="actions">
                      <button className="btn ghost small" onClick={() => setForm({ id: p.id, name: p.name, description: p.description || '', price: p.price })}>Editar</button>
                      {active && <button className="btn danger small" onClick={() => setDel(p)}>Desactivar</button>}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
      {form && (
        <div className="modal-bg" onClick={() => setForm(null)}>
          <form className="modal form" onClick={(e) => e.stopPropagation()} onSubmit={save}>
            <h3>{form.id ? `Editar producto #${form.id}` : 'Nuevo producto'}</h3>
            <label>Nombre<input value={form.name} onChange={set('name')} required /></label>
            <label>Descripción<input value={form.description} onChange={set('description')} /></label>
            <label>Precio<input type="number" step="0.01" min="0.01" value={form.price} onChange={set('price')} required /></label>
            <div className="row end">
              <button type="button" className="btn ghost" onClick={() => setForm(null)}>Cancelar</button>
              <button className="btn primary" disabled={busy}>{busy ? 'Guardando…' : 'Guardar'}</button>
            </div>
          </form>
        </div>
      )}
      {del && <Confirm text={`¿Desactivar "${del.name}"? Dejará de estar disponible para pedidos.`} onYes={() => deactivate(del)} onNo={() => setDel(null)} />}
    </section>
  )
}
