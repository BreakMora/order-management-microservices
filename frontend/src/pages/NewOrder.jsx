import { useState } from 'react'
import { api, money } from '../api.js'
import { Alert, useFlash, useLoad } from '../ui.jsx'

export default function NewOrder({ go }) {
  const { data: products, error, loading } = useLoad(() => api('/products'))
  const [qty, setQty] = useState({})
  const [busy, setBusy] = useState(false)
  const flash = useFlash()

  const lines = (products || []).filter((p) => qty[p.id] > 0)
  const total = lines.reduce((s, p) => s + p.price * qty[p.id], 0)
  const setQ = (id, v) => setQty({ ...qty, [id]: Math.max(0, Math.min(999, parseInt(v, 10) || 0)) })

  async function submit() {
    flash.clear(); setBusy(true)
    try {
      const o = await api('/orders', { method: 'POST', body: { items: lines.map((p) => ({ productId: p.id, quantity: qty[p.id] })) } })
      flash.ok(`Pedido #${o.id} creado (total ${money(o.total)}).`)
      setQty({})
    } catch (e) { flash.fail(e) } finally { setBusy(false) }
  }

  return (
    <section>
      <h2>Nuevo pedido</h2>
      <Alert>{error}</Alert>
      {flash.node}
      {loading && <p className="muted">Cargando…</p>}
      <div className="table-wrap">
        <table>
          <thead><tr><th>Producto</th><th>Precio</th><th>Cantidad</th><th>Subtotal</th></tr></thead>
          <tbody>
            {products?.map((p) => (
              <tr key={p.id}>
                <td data-l="Producto">{p.name}</td>
                <td data-l="Precio">{money(p.price)}</td>
                <td data-l="Cantidad">
                  <div className="qty">
                    <button className="btn ghost small" onClick={() => setQ(p.id, (qty[p.id] || 0) - 1)}>−</button>
                    <input type="number" min="0" value={qty[p.id] || 0} onChange={(e) => setQ(p.id, e.target.value)} />
                    <button className="btn ghost small" onClick={() => setQ(p.id, (qty[p.id] || 0) + 1)}>+</button>
                  </div>
                </td>
                <td data-l="Subtotal">{money(p.price * (qty[p.id] || 0))}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="row between total-bar">
        <strong>Total: {money(total)} <span className="muted">({lines.length} producto(s))</span></strong>
        <div className="row">
          <button className="btn ghost" onClick={() => go('orders')}>Ver mis pedidos</button>
          <button className="btn primary" disabled={!lines.length || busy} onClick={submit}>{busy ? 'Creando…' : 'Crear pedido'}</button>
        </div>
      </div>
    </section>
  )
}
