import { useState } from 'react'
import { api, fmtDate, STATUS_ES } from '../api.js'
import { Alert, Badge, Empty, Skeleton, useLoad } from '../ui.jsx'

const EVENTS = { ORDER_CREATED: 'Pedido creado', ORDER_STATUS_CHANGED: 'Cambio de estado' }

export default function Notifications() {
  const [input, setInput] = useState('')
  const [orderId, setOrderId] = useState('')
  const { data, error, loading, reload } = useLoad(() => api(orderId ? `/notifications?orderId=${encodeURIComponent(orderId)}` : '/notifications'), [orderId])
  return (
    <section>
      <div className="page-head"><div><h2>Notificaciones</h2><p className="muted">Correos enviados por cambios en los pedidos.</p></div></div>
      <form className="row filter" onSubmit={(e) => { e.preventDefault(); setOrderId(input.trim()) }}>
        <input type="number" min="1" placeholder="Filtrar por ID de pedido" value={input} onChange={(e) => setInput(e.target.value)} />
        <button className="btn primary">Filtrar</button>
        <button type="button" className="btn ghost" onClick={() => { setInput(''); setOrderId('') }}>Limpiar</button>
        <button type="button" className="btn ghost" onClick={reload}>Actualizar</button>
      </form>
      <Alert>{error}</Alert>
      {loading && !data && <Skeleton />}
      {data && !data.length && <Empty kind="bell" title="Sin notificaciones" text={orderId ? `No hay notificaciones para el pedido ${orderId}.` : 'Los avisos de pedidos aparecerán aquí.'} />}
      {data?.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>#</th><th>Usuario</th><th>Pedido</th><th>Evento</th><th>Estado pedido</th><th>Envío</th><th>Fecha</th></tr></thead>
            <tbody>
              {[...data].sort((a, b) => b.id - a.id).map((n) => (
                <tr key={n.id}>
                  <td data-l="#">{n.id}</td><td data-l="Usuario">{n.userId ?? '-'}</td><td data-l="Pedido">{n.orderId ?? '-'}</td>
                  <td data-l="Evento">{EVENTS[n.event] || n.event || '-'}</td><td data-l="Estado pedido">{n.orderStatus ? STATUS_ES[n.orderStatus] || n.orderStatus : '-'}</td>
                  <td data-l="Envío"><Badge value={n.status} /></td><td data-l="Fecha">{fmtDate(n.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
