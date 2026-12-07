import { useState } from 'react'
import { api, fmtDate, money, NEXT_STATUS, STATUS_ES } from '../api.js'
import Icon from '../Icon.jsx'
import { ProductImage } from '../ProductArt.jsx'
import { Alert, Badge, Confirm, Empty, Modal, Skeleton, Timeline, useFlash, useLoad } from '../ui.jsx'

const LABEL = { CONFIRMED: 'Confirmar', SHIPPED: 'Enviar', DELIVERED: 'Entregar', CANCELLED: 'Cancelar' }

export default function Orders({ session }) {
  const isAdmin = session.role === 'ADMIN'
  const { data, error, loading, reload } = useLoad(() => api('/orders'))
  const [detail, setDetail] = useState(null)
  const [pending, setPending] = useState(null)
  const flash = useFlash()

  const names = useLoad(() => api(isAdmin ? '/products?all=true' : '/products').catch(() => []))
  const [extra, setExtra] = useState({}) // nombres de productos que no están en /products (p. ej. desactivados)
  const pname = (id) => names.data?.find((p) => p.id === id)?.name || extra[id] || `Producto #${id}`
  const users = useLoad(() => (isAdmin ? api('/users').catch(() => []) : Promise.resolve([])))
  const uname = (id) => users.data?.find((u) => String(u.id) === String(id))?.name || id

  async function open(id) {
    flash.clear()
    try {
      const d = await api(`/orders/${id}`)
      setDetail(d)
      const known = (pid) => names.data?.some((p) => p.id === pid) || extra[pid]
      const missing = [...new Set((d.items || []).map((i) => i.productId))].filter((pid) => !known(pid))
      const found = {}
      await Promise.all(missing.map((pid) => api(`/products/${pid}`).then((pr) => { found[pid] = pr.name }).catch(() => {})))
      if (Object.keys(found).length) setExtra((x) => ({ ...x, ...found }))
    } catch (e) { flash.fail(e) }
  }
  async function change({ order, status }) {
    setPending(null)
    try {
      await api(`/orders/${order.id}/status`, { method: 'PATCH', body: { status } })
      flash.ok(`Pedido #${order.id} ahora está ${STATUS_ES[status].toLowerCase()}`)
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
      <div className="page-head"><div><h2>{isAdmin ? 'Todos los pedidos' : 'Mis pedidos'}</h2><p className="muted">{isAdmin ? 'Gestiona el estado de cada pedido.' : 'Consulta el estado y el detalle de tus pedidos.'}</p></div><button className="btn ghost small" onClick={reload}><Icon name="refresh" size={15} /> Actualizar</button></div>
      <Alert>{error}</Alert>
      {flash.node}
      {loading && !data && <Skeleton />}
      {data && !data.length && <Empty kind="orders" title="Todavía no hay pedidos" text={isAdmin ? 'Cuando los clientes hagan pedidos aparecerán aquí.' : 'Arma tu primer pedido desde el catálogo.'} />}
      {rows.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>#</th>{isAdmin && <th>Usuario</th>}<th>Estado</th><th>Total</th><th>Fecha</th><th></th></tr></thead>
            <tbody>
              {rows.map((o) => (
                <tr key={o.id}>
                  <td data-l="#">{o.id}</td>
                  {isAdmin && <td data-l="Usuario">{uname(o.userId)}</td>}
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
        <Modal wide onClose={() => setDetail(null)}>
          <>
            <div className="row between"><h3>Pedido #{detail.id}</h3><Badge value={detail.status} /></div>
            <Timeline status={detail.status} />
            <p className="muted">{fmtDate(detail.createdAt)}{isAdmin && ` · usuario ${uname(detail.userId)}`}</p>
            <div className="table-wrap">
              <table>
                <thead><tr><th>Producto</th><th>Cant.</th><th>Precio unit.</th><th>Subtotal</th></tr></thead>
                <tbody>
                  {detail.items?.map((i, k) => (
                    <tr key={k}>
                      <td data-l="Producto"><span className="with-thumb"><ProductImage name={pname(i.productId)} size={36} />{pname(i.productId)}</span></td><td data-l="Cant.">{i.quantity}</td>
                      <td data-l="Precio unit.">{money(i.unitPrice)}</td><td data-l="Subtotal">{money(i.subtotal ?? i.unitPrice * i.quantity)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <p className="row end"><strong>Total: {money(detail.total)}</strong></p>
            <div className="row end">{actions(detail)}<button className="btn ghost" onClick={() => setDetail(null)}>Cerrar</button></div>
          </>
        </Modal>
      )}
      {pending && <Confirm text={`¿Cancelar el pedido #${pending.order.id}? No se puede deshacer.`} onYes={() => change(pending)} onNo={() => setPending(null)} />}
    </section>
  )
}
