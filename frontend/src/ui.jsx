import { useCallback, useEffect, useRef, useState } from 'react'
import { STATUS_ES } from './api.js'

export function Alert({ kind = 'error', children, onClose }) {
  if (!children) return null
  return (
    <div className={`alert ${kind}`} role="alert">
      <span>{children}</span>
      {onClose && <button className="x" onClick={onClose} aria-label="Cerrar">×</button>}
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

export function useFlash() {
  const [msg, setMsg] = useState(null)
  const ok = (text) => setMsg({ kind: 'success', text })
  const fail = (e) => setMsg({ kind: 'error', text: e.message || String(e) })
  const clear = () => setMsg(null)
  const node = msg && <Alert kind={msg.kind} onClose={clear}>{msg.text}</Alert>
  return { ok, fail, clear, node }
}
