import { api, money } from '../api.js'
import { Alert, useLoad } from '../ui.jsx'

export default function Catalog({ go }) {
  const { data, error, loading } = useLoad(() => api('/products'))
  return (
    <section>
      <div className="row between"><h2>Catálogo</h2><button className="btn primary" onClick={() => go('new')}>Hacer un pedido</button></div>
      <Alert>{error}</Alert>
      {loading && <p className="muted">Cargando…</p>}
      {data && !data.length && <p className="muted">No hay productos disponibles.</p>}
      <div className="grid">
        {data?.map((p) => (
          <div className="card" key={p.id}>
            <h3>{p.name}</h3>
            <p className="muted">{p.description}</p>
            <strong className="price">{money(p.price)}</strong>
          </div>
        ))}
      </div>
    </section>
  )
}
