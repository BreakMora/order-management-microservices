const KEY = 'token'
let onUnauthorized = () => {}
export const setUnauthorizedHandler = (fn) => { onUnauthorized = fn }
// En dev usa localStorage para que la sesión sobreviva a recargas y pestañas; en producción, sessionStorage
const store = import.meta.env.DEV ? localStorage : sessionStorage
export const getToken = () => store.getItem(KEY)
export const setToken = (t) => store.setItem(KEY, t)
export const clearToken = () => store.removeItem(KEY)

export function parseJwt(token) {
  try {
    const b = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(decodeURIComponent(escape(atob(b))))
  } catch { return {} }
}

export async function api(path, { method = 'GET', body } = {}) {
  const headers = {}
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  let res
  try {
    res = await fetch(`/api${path}`, { method, headers, body: body !== undefined ? JSON.stringify(body) : undefined })
  } catch {
    throw new Error('No se pudo conectar con el servidor')
  }
  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { data = null }
  if (!res.ok) {
    // Sin token (login) un 401 son credenciales malas: no es sesión expirada
    if (res.status === 401 && token) { clearToken(); onUnauthorized() }
    throw new Error((data && data.message) || `Error ${res.status}`)
  }
  return data
}

export const NEXT_STATUS = {
  CREATED: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['DELIVERED'],
  DELIVERED: [],
  CANCELLED: [],
}
export const money = (n) => `$${Number(n ?? 0).toFixed(2)}`
export const fmtDate = (d) => (d ? new Date(d).toLocaleString() : '-')
