import { useMemo, useState } from 'react'
import { api, money } from '../api.js'
import { CartPanel, useCart } from '../cart.jsx'
import Icon from '../Icon.jsx'
import { ProductImage } from '../ProductArt.jsx'
import { Alert, Empty, Skeleton, useLoad, useToast } from '../ui.jsx'

const norm = (s) => String(s || '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()
const SORTS = {
  name: (a, b) => a.name.localeCompare(b.name),
  asc: (a, b) => a.price - b.price,
  desc: (a, b) => b.price - a.price,
}

function ProductCard({ p }) {
  const cart = useCart()
  const toast = useToast()
  const [qty, setQty] = useState(1)
  const inCart = cart.items.find((i) => i.id === p.id)?.qty || 0
  const setQ = (v) => setQty(Math.max(1, Math.min(999, parseInt(v, 10) || 1)))
  const add = () => { cart.add(p, qty); toast.ok(`${p.name} agregado al pedido (${qty}).`); setQty(1) }
  return (
    <article className="card product">
      <ProductImage name={p.name} size={120} className="product-img" />
      <h3>{p.name}</h3>
      <p className="muted desc">{p.description || 'Sin descripción'}</p>
      <div className="row between">
        <strong className="price">{money(p.price)}</strong>
        {inCart > 0 && <span className="chip">{inCart} en tu pedido</span>}
      </div>
      <div className="qty">
        <button className="btn ghost small icon-btn" aria-label="Restar" onClick={() => setQ(qty - 1)}><Icon name="minus" size={14} /></button>
        <input type="number" min="1" max="999" aria-label="Cantidad" value={qty} onChange={(e) => setQ(e.target.value)} />
        <button className="btn ghost small icon-btn" aria-label="Sumar" onClick={() => setQ(qty + 1)}><Icon name="plus" size={14} /></button>
      </div>
      <button className="btn primary block" onClick={add}><Icon name="cart" /> Agregar al pedido</button>
    </article>
  )
}

export default function Catalog({ go }) {
  const { data, error, loading } = useLoad(() => api('/products'))
  const [q, setQ] = useState('')
  const [sort, setSort] = useState('name')

  const list = useMemo(() => {
    const t = norm(q)
    return (data || []).filter((p) => !t || norm(p.name).includes(t) || norm(p.description).includes(t)).sort(SORTS[sort])
  }, [data, q, sort])

  return (
    <div className="split">
      <section>
        <div className="page-head"><div><h2>Catálogo</h2><p className="muted">Elige productos y agrégalos a tu pedido.</p></div></div>
        <div className="toolbar">
          <label className="search"><Icon name="search" size={16} />
            <input type="search" placeholder="Buscar producto" aria-label="Buscar producto" value={q} onChange={(e) => setQ(e.target.value)} />
          </label>
          <label className="select-wrap">Ordenar
            <select value={sort} onChange={(e) => setSort(e.target.value)}>
              <option value="name">Nombre (A-Z)</option>
              <option value="asc">Precio: menor a mayor</option>
              <option value="desc">Precio: mayor a menor</option>
            </select>
          </label>
        </div>
        <Alert>{error}</Alert>
        {loading && !data && <Skeleton cards rows={6} />}
        {data && !data.length && <Empty kind="box" title="Aún no hay productos" text="Vuelve más tarde, el catálogo se está preparando." />}
        {data?.length > 0 && !list.length && <Empty kind="search" title="Sin resultados" text={`No encontramos productos para "${q}".`}><button className="btn ghost" onClick={() => setQ('')}>Limpiar búsqueda</button></Empty>}
        <div className="grid">{list.map((p) => <ProductCard key={p.id} p={p} />)}</div>
      </section>
      <aside className="aside"><CartPanel go={go} /></aside>
    </div>
  )
}
