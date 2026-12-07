import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import { api, money } from './api.js'
import Icon from './Icon.jsx'
import { ProductImage } from './ProductArt.jsx'
import { Empty, useBusy, useToast } from './ui.jsx'

const Ctx = createContext(null)
export const useCart = () => useContext(Ctx)
const KEY = 'cart'
const MAX = 999

function load() {
  try { return JSON.parse(sessionStorage.getItem(KEY)) || [] } catch { return [] }
}

// Carrito del USER: vive durante la sesión del navegador
export function CartProvider({ children }) {
  const [items, setItems] = useState(load)
  const [open, setOpen] = useState(false)
  useEffect(() => {
    try { sessionStorage.setItem(KEY, JSON.stringify(items)) } catch { /* sin almacenamiento */ }
  }, [items])

  const value = useMemo(() => {
    const clamp = (n) => Math.max(0, Math.min(MAX, n))
    return {
      items, open, setOpen,
      count: items.reduce((s, i) => s + i.qty, 0),
      total: items.reduce((s, i) => s + i.price * i.qty, 0),
      add: (p, qty = 1) => setItems((cur) => {
        const f = cur.find((i) => i.id === p.id)
        if (f) return cur.map((i) => (i.id === p.id ? { ...i, qty: clamp(i.qty + qty) } : i))
        return [...cur, { id: p.id, name: p.name, price: p.price, qty: clamp(qty) }]
      }),
      setQty: (id, qty) => setItems((cur) => cur.map((i) => (i.id === id ? { ...i, qty: clamp(qty) } : i)).filter((i) => i.qty > 0)),
      remove: (id) => setItems((cur) => cur.filter((i) => i.id !== id)),
      clear: () => setItems([]),
    }
  }, [items, open])
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>
}

// Resumen del pedido; termina en "Confirmar pedido" (POST /api/orders)
export function CartPanel({ go }) {
  const cart = useCart()
  const toast = useToast()
  const [busy, run] = useBusy()

  const confirm = () => run(async () => {
    try {
      const o = await api('/orders', { method: 'POST', body: { items: cart.items.map((i) => ({ productId: i.id, quantity: i.qty })) } })
      toast.ok(`Pedido #${o.id} creado por ${money(o.total)}.`)
      cart.clear(); cart.setOpen(false); go('orders')
    } catch (e) { toast.fail(e) }
  })

  return (
    <div className="cart">
      <div className="cart-head">
        <h3><Icon name="cart" /> Tu pedido</h3>
        {cart.items.length > 0 && <button className="link" onClick={cart.clear}>Vaciar</button>}
      </div>
      {!cart.items.length ? (
        <Empty kind="box" title="Tu pedido está vacío" text="Agrega productos desde el catálogo." compact />
      ) : (
        <>
          <ul className="cart-list">
            {cart.items.map((i) => (
              <li key={i.id}>
                <ProductImage name={i.name} size={44} />
                <div className="cart-info">
                  <strong>{i.name}</strong>
                  <span className="muted">{money(i.price)} c/u</span>
                  <div className="qty">
                    <button className="btn ghost small icon-btn" aria-label="Restar" onClick={() => cart.setQty(i.id, i.qty - 1)}><Icon name="minus" size={14} /></button>
                    <input type="number" min="1" max={MAX} aria-label="Cantidad" value={i.qty} onChange={(e) => cart.setQty(i.id, parseInt(e.target.value, 10) || 0)} />
                    <button className="btn ghost small icon-btn" aria-label="Sumar" onClick={() => cart.setQty(i.id, i.qty + 1)}><Icon name="plus" size={14} /></button>
                  </div>
                </div>
                <div className="cart-line">
                  <strong>{money(i.price * i.qty)}</strong>
                  <button className="icon-only" aria-label={`Quitar ${i.name}`} onClick={() => cart.remove(i.id)}><Icon name="trash" size={16} /></button>
                </div>
              </li>
            ))}
          </ul>
          <div className="cart-total"><span>Total</span><strong>{money(cart.total)}</strong></div>
          <button className="btn primary block" disabled={busy} onClick={confirm}>
            <Icon name="check" /> {busy ? 'Creando pedido…' : 'Confirmar pedido'}
          </button>
        </>
      )}
    </div>
  )
}
