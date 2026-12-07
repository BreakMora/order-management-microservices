import { api, STATUS_ES } from '../api.js'
import Icon from '../Icon.jsx'
import { Alert, Skeleton, useLoad } from '../ui.jsx'

const FLOW = ['CREATED', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED']

function Stat({ icon, label, value, tone = '' }) {
  return (
    <div className={`card stat ${tone}`}>
      <span className="stat-ico"><Icon name={icon} size={20} /></span>
      <div><div className="stat-val">{value}</div><div className="muted">{label}</div></div>
    </div>
  )
}

// Resumen calculado en el front con los endpoints existentes
export default function Home({ go }) {
  const { data, error, loading } = useLoad(async () => {
    const [products, orders, notifs, users] = await Promise.all([
      api('/products?all=true'), api('/orders'), api('/notifications'), api('/users'),
    ])
    return { products, orders, notifs, users }
  })
  if (loading && !data) return <><h2>Inicio</h2><Skeleton rows={5} /></>
  if (!data) return <><h2>Inicio</h2><Alert>{error}</Alert></>
  const { products, orders, notifs, users } = data
  const byStatus = (s) => orders.filter((o) => o.status === s).length
  const revenue = orders.filter((o) => o.status !== 'CANCELLED').reduce((s, o) => s + Number(o.total || 0), 0)
  const max = Math.max(1, ...FLOW.map(byStatus))
  return (
    <section>
      <div className="page-head"><div><h2>Inicio</h2><p className="muted">Resumen general del sistema.</p></div></div>
      <div className="stats">
        <Stat icon="tag" label="Productos activos" value={products.filter((p) => p.active !== false).length} />
        <Stat icon="list" label="Pedidos en total" value={orders.length} />
        <Stat icon="users" label="Usuarios activos" value={users.filter((u) => u.active !== false).length} />
        <Stat icon="chart" label="Ventas (sin cancelados)" value={`$${revenue.toFixed(2)}`} />
        <Stat icon="mail" label="Notificaciones enviadas" value={notifs.filter((n) => n.status === 'SENT').length} tone="ok" />
        <Stat icon="alert" label="Notificaciones fallidas" value={notifs.filter((n) => n.status === 'FAILED').length} tone="bad" />
      </div>
      <div className="card">
        <div className="row between"><h3>Pedidos por estado</h3><button className="btn ghost small" onClick={() => go('orders')}>Ver pedidos</button></div>
        <ul className="bars">
          {FLOW.map((s) => (
            <li key={s}>
              <span className="bar-label">{STATUS_ES[s]}</span>
              <span className="bar-track"><span className={`bar-fill b-${s.toLowerCase()}`} style={{ width: `${(byStatus(s) / max) * 100}%` }} /></span>
              <strong>{byStatus(s)}</strong>
            </li>
          ))}
        </ul>
      </div>
    </section>
  )
}
