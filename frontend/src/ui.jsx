import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { STATUS_ES } from './api.js'
import Icon from './Icon.jsx'
import { EmptyArt } from './ProductArt.jsx'

export function Alert({ kind = 'error', children, onClose }) {
  if (!children) return null
  return (
    <div className={`alert ${kind}`} role="alert">
      <Icon name={kind === 'success' ? 'check' : kind === 'info' ? 'info' : 'alert'} size={16} />
      <span className="grow">{children}</span>
      {onClose && <button className="x" onClick={onClose} aria-label="Cerrar"><Icon name="x" size={14} /></button>}
    </div>
  )
}

export function Badge({ value }) {
  return <span className={`badge b-${String(value).toLowerCase()}`}>{STATUS_ES[value] || value}</span>
}

export function Modal({ onClose, wide, children }) {
  useEffect(() => {
    const h = (e) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', h)
    return () => window.removeEventListener('keydown', h)
  }, [onClose])
  return (
    <div className="modal-bg" onClick={onClose}>
      <div className={wide ? 'modal wide' : 'modal'} onClick={(e) => e.stopPropagation()}>{children}</div>
    </div>
  )
}

export function Confirm({ text, onYes, onNo }) {
  return (
    <Modal onClose={onNo}>
      <p>{text}</p>
      <div className="row end">
        <button className="btn ghost" onClick={onNo}>Cancelar</button>
        <button className="btn danger" onClick={onYes}>Confirmar</button>
      </div>
    </Modal>
  )
}

// Evita envíos simultáneos: el candado es síncrono (ref), no depende del render
export function useBusy() {
  const [busy, setBusy] = useState(false)
  const lock = useRef(false)
  const run = async (fn) => {
    if (lock.current) return
    lock.current = true; setBusy(true)
    try { await fn() } finally { lock.current = false; setBusy(false) }
  }
  return [busy, run]
}

export function useLoad(fn, deps = []) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const reload = useCallback(async () => {
    setLoading(true); setError('')
    try { setData(await fn()) } catch (e) { setError(e.message) } finally { setLoading(false) }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)
  useEffect(() => { reload() }, [reload])
  return { data, error, loading, reload }
}

// Compatibilidad: los avisos de las pantallas salen como toasts
export function useFlash() {
  const t = useToast()
  return { ok: t.ok, fail: t.fail, clear: () => {}, node: null }
}

const ToastCtx = createContext({ ok: () => {}, fail: () => {} })
export const useToast = () => useContext(ToastCtx)

export function ToastProvider({ children }) {
  const [list, setList] = useState([])
  const seq = useRef(0)
  const push = useCallback((kind, text) => {
    const id = ++seq.current
    setList((l) => [...l.slice(-3), { id, kind, text }])
    setTimeout(() => setList((l) => l.filter((t) => t.id !== id)), kind === 'error' ? 7000 : 4000)
  }, [])
  const api = useRef({
    ok: (text) => push('success', text),
    fail: (e) => push('error', e?.message || String(e)),
  }).current
  return (
    <ToastCtx.Provider value={api}>
      {children}
      <div className="toasts" aria-live="polite">
        {list.map((t) => (
          <div key={t.id} className={`toast ${t.kind}`} role="status">
            <Icon name={t.kind === 'success' ? 'check' : 'alert'} size={18} />
            <span className="grow">{t.text}</span>
            <button className="x" aria-label="Cerrar" onClick={() => setList((l) => l.filter((x) => x.id !== t.id))}><Icon name="x" size={14} /></button>
          </div>
        ))}
      </div>
    </ToastCtx.Provider>
  )
}

export function Skeleton({ rows = 4, cards = false }) {
  if (cards) {
    return <div className="grid">{Array.from({ length: rows }, (_, i) => <div key={i} className="card sk-card"><div className="sk sk-img" /><div className="sk sk-line" /><div className="sk sk-line short" /></div>)}</div>
  }
  return <div className="card" aria-busy="true">{Array.from({ length: rows }, (_, i) => <div key={i} className="sk sk-row" />)}</div>
}

export function Empty({ kind = 'box', title, text, compact, children }) {
  return (
    <div className={compact ? 'empty compact' : 'empty'}>
      <EmptyArt kind={kind} size={compact ? 96 : 140} />
      <strong>{title}</strong>
      {text && <p className="muted">{text}</p>}
      {children}
    </div>
  )
}

const FLOW = ['CREATED', 'CONFIRMED', 'SHIPPED', 'DELIVERED']
export function Timeline({ status }) {
  if (status === 'CANCELLED') {
    return <div className="timeline cancelled"><span className="dot"><Icon name="x" size={14} /></span><strong>Pedido cancelado</strong></div>
  }
  const at = FLOW.indexOf(status)
  return (
    <ol className="timeline">
      {FLOW.map((s, i) => (
        <li key={s} className={i < at ? 'done' : i === at ? 'current' : ''}>
          <span className="dot">{i < at ? <Icon name="check" size={14} /> : i + 1}</span>
          <span className="tl-label">{STATUS_ES[s]}</span>
        </li>
      ))}
    </ol>
  )
}
