import { useCallback, useEffect, useState } from 'react'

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
  return <span className={`badge b-${String(value).toLowerCase()}`}>{value}</span>
}

export function Confirm({ text, onYes, onNo }) {
  return (
    <div className="modal-bg" onClick={onNo}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <p>{text}</p>
        <div className="row end">
          <button className="btn ghost" onClick={onNo}>Cancelar</button>
          <button className="btn danger" onClick={onYes}>Confirmar</button>
        </div>
      </div>
    </div>
  )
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
