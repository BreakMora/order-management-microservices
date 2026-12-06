import { useState } from 'react'
import { api, fmtDate, money, NEXT_STATUS } from '../api.js'
import { Alert, Badge, Confirm, useFlash, useLoad } from '../ui.jsx'

const LABEL = { CONFIRMED: 'Confirmar', SHIPPED: 'Enviar', DELIVERED: 'Entregar', CANCELLED: 'Cancelar' }

export default function Orders({ session }) {
  const isAdmin = session.role === 'ADMIN'
  const { data, error, loading, reload } = useLoad(() => api('/orders'))
  const [detail, setDetail] = useState(null)
  const [pending, setPending] = useState(null)
  const flash = useFlash()

  const names = useLoad(() => api(isAdmin ? '/products?all=true' : '/products').catch(() => []))
  const pname = (id) => names.data?.find((p) => p.id === id)?.name || `Producto #${id}`

  async function open(id) {
    flash.clear()
    try { setDetail(await api(`/orders/${id}`)) } catch (e) { flash.fail(e) }
  }
  async function change({ order, status }) {
    setPending(null)
    try {
      await api(`/orders/${order.id}/status`, { method: 'PATCH', body: { status } })
      flash.ok(`Pedido #${order.id} → ${status}`)
      setDetail(null); reload()
    } catch (e) { flash.fail(e) }
  }
  const actions = (o) => isAdmin && NEXT_STATUS[o.status]?.map((s) => (
    <button key={s} className={`btn small ${s === 'CANCELLED' ? 'danger' : 'primary'}`}
      onClick={() => (s === 'CANCELLED' ? setPending({ order: o, status: s }) : change({ order: o, status: s }))}>
      {LABEL[s]}
    </button>
  ))

  const rows = [...(data || [])].sort((a, b) => b.id - a.id)
  return (
    <section>
      <div className="row between"><h2>{isAdmin ? 'Todos los pedidos' : 'Mis pedidos'}</h2><button className="btn ghost small" onClick={reload}>Actualizar</button></div>
      <Alert>{error}</Alert>
      {flash.node}
      {loading && <p className="muted">Cargando…</p>}
      {data && !data.length && <p className="muted">No hay pedidos.</p>}
      {rows.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>#</th>{isAdmin && <th>Usuario</th>}<th>Estado</th><th>Total</th><th>Fecha</th><th></th></tr></thead>
            <tbody>
              {rows.map((o) => (
                <tr key={o.id}>
                  <td data-l="#">{o.id}</td>
                  {isAdmin && <td data-l="Usuario">{o.userId}</td>}
                  <td data-l="Estado"><Badge value={o.status} /></td>
                  <td data-l="Total">{money(o.total)}</td>
                  <td data-l="Fecha">{fmtDate(o.createdAt)}</td>
                  <td className="actions"><button className="btn ghost small" onClick={() => open(o.id)}>Detalle</button>{actions(o)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {detail && (
        <div className="modal-bg" onClick={() => setDetail(null)}>
          <div className="modal wide" onClick={(e) => e.stopPropagation()}>
            <div className="row between"><h3>Pedido #{detail.id}</h3><Badge value={detail.status} /></div>
            <p className="muted">{fmtDate(detail.createdAt)}{isAdmin && ` · usuario ${detail.userId}`}</p>
            <div className="table-wrap">
              <table>
                <thead><tr><th>Producto</th><th>Cant.</th><th>Precio unit.</th><th>Subtotal</th></tr></thead>
                <tbody>
                  {detail.items?.map((i, k) => (
                    <tr key={k}>
                      <td data-l="Producto">{pname(i.productId)}</td><td data-l="Cant.">{i.quantity}</td>
                      <td data-l="Precio unit.">{money(i.unitPrice)}</td><td data-l="Subtotal">{money(i.subtotal ?? i.unitPrice * i.quantity)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <p className="row end"><strong>Total: {money(detail.total)}</strong></p>
            <div className="row end">{actions(detail)}<button className="btn ghost" onClick={() => setDetail(null)}>Cerrar</button></div>
          </div>
        </div>
      )}
      {pending && <Confirm text={`¿Cancelar el pedido #${pending.order.id}? No se puede deshacer.`} onYes={() => change(pending)} onNo={() => setPending(null)} />}
    </section>
  )
}
