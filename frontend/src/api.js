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

const FIELDS = { phone: 'Teléfono', email: 'Correo', name: 'Nombre', username: 'Usuario', password: 'Contraseña', price: 'Precio', description: 'Descripción', quantity: 'Cantidad', items: 'Productos', productId: 'Producto', status: 'Estado' }
// Convierte "phone: el tamaño debe estar entre 0 y 30" en "Teléfono: máximo 30 caracteres"
function friendly(msg) {
  return msg.split(/,\s(?=[\w.\[\]]+: )/).map((part) => {
    const m = part.match(/^([\w.\[\]]+): (.*)$/)
    if (!m) return part
    const label = FIELDS[m[1].replace(/^items\[\d+\]\./, '')] || m[1]
    const size = m[2].match(/entre (\d+) y (\d+)/)
    const text = size ? (size[1] === '0' ? `máximo ${size[2]} caracteres` : `entre ${size[1]} y ${size[2]} caracteres`) : m[2]
    return `${label}: ${text}`
  }).join('. ')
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
    // 401 fuera del login = sesión inválida, vencida o sin token: volver al login
    if (res.status === 401 && path !== '/auth/login') { clearToken(); onUnauthorized() }
    throw new Error(friendly((data && data.message) || `Error ${res.status}`))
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
export const STATUS_ES = { CREATED: 'Creado', CONFIRMED: 'Confirmado', SHIPPED: 'Enviado', DELIVERED: 'Entregado', CANCELLED: 'Cancelado' }
export const money = (n) => `$${Number(n ?? 0).toFixed(2)}`
export const fmtDate = (d) => (d ? new Date(d).toLocaleString() : '-')
