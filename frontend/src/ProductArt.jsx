import { useId } from 'react'

const B = '#3b5bdb'
const D = '#2f49b0'
const L = '#e7ecff'
const M = '#c5d0fa'
const G = '#6b7385'
const G2 = '#e1e5ee'
const G3 = '#f8f9fc'
const A = '#f59f00'
const W = '#ffffff'

const KEYWORDS = [
  ['keyboard', ['teclado', 'keyboard']],
  ['mouse', ['mouse', 'raton']],
  ['monitor', ['monitor', 'pantalla', 'display']],
  ['laptop', ['laptop', 'portatil', 'notebook', 'macbook']],
  ['headphones', ['audifono', 'auricular', 'headphone', 'headset', 'diadema']],
  ['chair', ['silla', 'chair']],
  ['camera', ['camara', 'webcam', 'camera']],
  ['printer', ['impresora', 'printer']],
  ['phone', ['celular', 'telefono', 'smartphone', 'movil', 'iphone', 'phone']],
  ['storage', ['disco', 'ssd', 'hdd', 'almacenamiento', 'usb', 'memoria', 'pendrive', 'storage']],
  ['router', ['router', 'wifi', 'modem', 'switch']],
  ['cable', ['cable', 'adaptador', 'cargador', 'hub', 'accesorio', 'soporte']],
]

export function productKind(name) {
  const text = String(name ?? '')
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .toLowerCase()
  for (const [kind, words] of KEYWORDS) {
    if (words.some((w) => text.includes(w))) return kind
  }
  return 'generic'
}

const ART = {
  keyboard: (
    <g>
      <rect x="10" y="32" width="76" height="36" rx="7" fill={B} />
      <rect x="10" y="60" width="76" height="8" rx="4" fill={D} />
      <g fill={W}>
        <rect x="16" y="38" width="8" height="7" rx="2" />
        <rect x="27" y="38" width="8" height="7" rx="2" />
        <rect x="38" y="38" width="8" height="7" rx="2" />
        <rect x="49" y="38" width="8" height="7" rx="2" />
        <rect x="60" y="38" width="8" height="7" rx="2" />
        <rect x="71" y="38" width="9" height="7" rx="2" />
        <rect x="16" y="48" width="8" height="7" rx="2" />
        <rect x="27" y="48" width="8" height="7" rx="2" />
        <rect x="38" y="48" width="8" height="7" rx="2" />
        <rect x="49" y="48" width="8" height="7" rx="2" />
        <rect x="60" y="48" width="20" height="7" rx="2" />
      </g>
      <rect x="30" y="58" width="36" height="5" rx="2.5" fill={M} />
    </g>
  ),
  mouse: (
    <g>
      <rect x="28" y="12" width="40" height="70" rx="20" fill={B} />
      <path d="M28 40 H68 V62 a20 20 0 0 1 -20 20 a20 20 0 0 1 -20 -20 Z" fill={D} />
      <path d="M28 40 V32 a20 20 0 0 1 20 -20 V40 Z" fill={B} />
      <rect x="46" y="12" width="4" height="28" fill={D} />
      <rect x="43" y="22" width="10" height="14" rx="5" fill={A} />
      <rect x="34" y="50" width="28" height="4" rx="2" fill={M} opacity="0.6" />
    </g>
  ),
  monitor: (
    <g>
      <rect x="10" y="16" width="76" height="50" rx="7" fill={D} />
      <rect x="15" y="21" width="66" height="40" rx="3" fill={L} />
      <path d="M15 52 L34 36 L48 48 L58 40 L81 58 V58 a3 3 0 0 1 -3 3 H18 a3 3 0 0 1 -3 -3 Z" fill={B} />
      <circle cx="66" cy="30" r="5" fill={A} />
      <path d="M42 66 H54 L56 78 H40 Z" fill={G} />
      <rect x="28" y="77" width="40" height="7" rx="3.5" fill={B} />
    </g>
  ),
  laptop: (
    <g>
      <rect x="20" y="18" width="56" height="42" rx="6" fill={D} />
      <rect x="25" y="23" width="46" height="32" rx="2" fill={L} />
      <path d="M25 46 L38 35 L48 44 L56 38 L71 50 V53 a2 2 0 0 1 -2 2 H27 a2 2 0 0 1 -2 -2 Z" fill={B} />
      <circle cx="61" cy="30" r="3.5" fill={A} />
      <path d="M8 62 H88 V66 a6 6 0 0 1 -6 6 H14 a6 6 0 0 1 -6 -6 Z" fill={B} />
      <rect x="38" y="62" width="20" height="4" rx="2" fill={M} />
    </g>
  ),
  headphones: (
    <g>
      <path d="M20 58 V46 a28 28 0 0 1 56 0 V58" fill="none" stroke={D} strokeWidth="7" strokeLinecap="round" />
      <rect x="12" y="50" width="20" height="30" rx="9" fill={B} />
      <rect x="64" y="50" width="20" height="30" rx="9" fill={B} />
      <rect x="22" y="56" width="10" height="18" rx="5" fill={D} />
      <rect x="64" y="56" width="10" height="18" rx="5" fill={D} />
      <circle cx="48" cy="18" r="3.5" fill={A} />
    </g>
  ),
  chair: (
    <g>
      <rect x="30" y="8" width="36" height="38" rx="12" fill={B} />
      <rect x="37" y="15" width="22" height="24" rx="7" fill={D} />
      <rect x="22" y="46" width="52" height="12" rx="6" fill={B} />
      <rect x="22" y="52" width="52" height="6" rx="3" fill={D} />
      <rect x="45" y="58" width="6" height="16" fill={G} />
      <path d="M22 80 L48 74 L74 80" fill="none" stroke={G} strokeWidth="5" strokeLinecap="round" strokeLinejoin="round" />
      <circle cx="22" cy="83" r="4" fill={D} />
      <circle cx="74" cy="83" r="4" fill={D} />
      <circle cx="48" cy="84" r="4" fill={D} />
      <rect x="14" y="40" width="6" height="14" rx="3" fill={A} />
    </g>
  ),
  camera: (
    <g>
      <rect x="10" y="28" width="76" height="46" rx="10" fill={B} />
      <path d="M32 28 L37 20 H59 L64 28 Z" fill={D} />
      <circle cx="48" cy="51" r="19" fill={W} />
      <circle cx="48" cy="51" r="14" fill={D} />
      <circle cx="48" cy="51" r="7" fill={M} />
      <circle cx="44" cy="47" r="2.5" fill={W} />
      <circle cx="74" cy="38" r="4" fill={A} />
      <rect x="16" y="36" width="12" height="5" rx="2.5" fill={M} />
    </g>
  ),
  printer: (
    <g>
      <rect x="26" y="12" width="44" height="26" rx="4" fill={W} stroke={M} strokeWidth="3" />
      <rect x="33" y="20" width="30" height="3" rx="1.5" fill={M} />
      <rect x="33" y="27" width="20" height="3" rx="1.5" fill={M} />
      <rect x="10" y="34" width="76" height="34" rx="9" fill={B} />
      <rect x="10" y="58" width="76" height="10" rx="5" fill={D} />
      <circle cx="74" cy="45" r="3.5" fill={A} />
      <rect x="20" y="42" width="22" height="5" rx="2.5" fill={M} />
      <rect x="24" y="58" width="48" height="22" rx="4" fill={W} stroke={G2} strokeWidth="3" />
      <rect x="31" y="66" width="34" height="3" rx="1.5" fill={G2} />
      <rect x="31" y="72" width="22" height="3" rx="1.5" fill={G2} />
    </g>
  ),
  phone: (
    <g>
      <rect x="26" y="8" width="44" height="80" rx="10" fill={D} />
      <rect x="31" y="16" width="34" height="62" rx="4" fill={L} />
      <rect x="40" y="11" width="16" height="3" rx="1.5" fill={B} />
      <rect x="36" y="22" width="24" height="16" rx="4" fill={B} />
      <circle cx="42" cy="28" r="2.5" fill={A} />
      <rect x="36" y="44" width="24" height="4" rx="2" fill={M} />
      <rect x="36" y="52" width="16" height="4" rx="2" fill={M} />
      <rect x="40" y="82" width="16" height="3" rx="1.5" fill={M} />
    </g>
  ),
  storage: (
    <g>
      <rect x="14" y="18" width="68" height="60" rx="10" fill={B} />
      <rect x="14" y="62" width="68" height="16" rx="8" fill={D} />
      <circle cx="48" cy="40" r="17" fill={D} />
      <circle cx="48" cy="40" r="11" fill={M} />
      <circle cx="48" cy="40" r="4" fill={D} />
      <path d="M48 40 L64 28" stroke={A} strokeWidth="4" strokeLinecap="round" />
      <circle cx="26" cy="70" r="3" fill={A} />
      <rect x="40" y="68" width="30" height="4" rx="2" fill={M} />
    </g>
  ),
  router: (
    <g>
      <path d="M24 36 L18 14" stroke={D} strokeWidth="5" strokeLinecap="round" />
      <path d="M72 36 L78 14" stroke={D} strokeWidth="5" strokeLinecap="round" />
      <circle cx="18" cy="13" r="4" fill={A} />
      <circle cx="78" cy="13" r="4" fill={A} />
      <rect x="10" y="34" width="76" height="30" rx="10" fill={B} />
      <rect x="10" y="54" width="76" height="10" rx="5" fill={D} />
      <circle cx="26" cy="46" r="3.5" fill={W} />
      <circle cx="37" cy="46" r="3.5" fill={W} />
      <circle cx="48" cy="46" r="3.5" fill={M} />
      <rect x="60" y="43" width="18" height="6" rx="3" fill={M} />
      <path d="M34 80 a20 20 0 0 1 28 0" fill="none" stroke={M} strokeWidth="4" strokeLinecap="round" />
      <path d="M40 86 a11 11 0 0 1 16 0" fill="none" stroke={B} strokeWidth="4" strokeLinecap="round" />
    </g>
  ),
  cable: (
    <g>
      <rect x="10" y="10" width="20" height="22" rx="5" fill={D} />
      <rect x="15" y="4" width="4" height="8" rx="2" fill={G} />
      <rect x="21" y="4" width="4" height="8" rx="2" fill={G} />
      <path d="M20 32 V44 C20 62 34 56 48 62 C62 68 76 60 76 64 V70" fill="none" stroke={B} strokeWidth="7" strokeLinecap="round" />
      <path d="M20 32 V44 C20 62 34 56 48 62" fill="none" stroke={D} strokeWidth="2" strokeLinecap="round" opacity="0.5" />
      <rect x="64" y="68" width="24" height="18" rx="5" fill={D} />
      <rect x="70" y="73" width="12" height="8" rx="2" fill={M} />
      <circle cx="26" cy="21" r="2.5" fill={A} />
    </g>
  ),
  generic: (
    <g>
      <path d="M48 14 L84 28 V66 L48 82 L12 66 V28 Z" fill={B} />
      <path d="M48 14 L84 28 L48 42 L12 28 Z" fill={M} />
      <path d="M48 42 V82 L12 66 V28 Z" fill={B} />
      <path d="M48 42 V82 L84 66 V28 Z" fill={D} />
      <path d="M36 21 L72 35 V46 L60 41 V30 L24 16 Z" fill={A} opacity="0.95" />
      <path d="M20 42 L38 50 V60" fill="none" stroke={M} strokeWidth="3" strokeLinecap="round" opacity="0.6" />
    </g>
  ),
}

export function ProductImage({ name, size = 64, className }) {
  const gid = useId().replace(/:/g, '')
  const art = ART[productKind(name)] || ART.generic
  return (
    <svg
      viewBox="0 0 96 96"
      width={size}
      height={size}
      className={className}
      aria-hidden="true"
      focusable="false"
    >
      <defs>
        <linearGradient id={`pi-bg-${gid}`} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor={L} />
          <stop offset="1" stopColor={M} stopOpacity="0.55" />
        </linearGradient>
      </defs>
      <rect width="96" height="96" rx="22" fill={`url(#pi-bg-${gid})`} />
      <g transform="translate(9.6 9.6) scale(0.8)">{art}</g>
    </svg>
  )
}

const EMPTY = {
  box: (
    <g>
      <ellipse cx="80" cy="104" rx="46" ry="7" fill={G2} />
      <path d="M32 54 L80 44 L128 54 L80 66 Z" fill={M} />
      <path d="M32 54 V90 L80 102 V66 Z" fill={B} />
      <path d="M128 54 V90 L80 102 V66 Z" fill={D} />
      <path d="M32 54 L16 36 L62 30 L80 44 Z" fill={L} stroke={M} strokeWidth="2" strokeLinejoin="round" />
      <path d="M128 54 L144 36 L98 30 L80 44 Z" fill={L} stroke={M} strokeWidth="2" strokeLinejoin="round" />
      <rect x="62" y="76" width="36" height="6" rx="3" fill={M} />
      <circle cx="80" cy="22" r="5" fill={A} />
      <circle cx="104" cy="14" r="3" fill={M} />
      <circle cx="56" cy="16" r="2.5" fill={M} />
    </g>
  ),
  orders: (
    <g>
      <ellipse cx="80" cy="110" rx="40" ry="5" fill={G2} />
      <rect x="34" y="14" width="92" height="94" rx="12" fill={B} />
      <rect x="42" y="24" width="76" height="76" rx="6" fill={G3} />
      <rect x="60" y="8" width="40" height="18" rx="8" fill={D} />
      <circle cx="80" cy="14" r="3.5" fill={A} />
      <g fill={M}>
        <rect x="52" y="42" width="12" height="12" rx="3" />
        <rect x="52" y="64" width="12" height="12" rx="3" />
        <rect x="52" y="86" width="12" height="6" rx="3" opacity="0" />
      </g>
      <g fill={G2}>
        <rect x="72" y="45" width="36" height="6" rx="3" />
        <rect x="72" y="67" width="28" height="6" rx="3" />
      </g>
      <path d="M62 90 H108" stroke={G2} strokeWidth="3" strokeLinecap="round" strokeDasharray="2 7" />
    </g>
  ),
  search: (
    <g>
      <ellipse cx="80" cy="108" rx="44" ry="5" fill={G2} />
      <circle cx="70" cy="52" r="34" fill={L} stroke={B} strokeWidth="9" />
      <path d="M95 77 L128 106" stroke={D} strokeWidth="13" strokeLinecap="round" />
      <path d="M58 40 a16 16 0 0 1 12 -5" fill="none" stroke={W} strokeWidth="4" strokeLinecap="round" />
      <path d="M58 60 q12 -10 24 0" fill="none" stroke={G} strokeWidth="4" strokeLinecap="round" />
      <circle cx="59" cy="46" r="3.5" fill={G} />
      <circle cx="81" cy="46" r="3.5" fill={G} />
      <circle cx="132" cy="28" r="5" fill={A} />
      <circle cx="28" cy="22" r="3" fill={M} />
      <circle cx="140" cy="60" r="2.5" fill={M} />
    </g>
  ),
  bell: (
    <g>
      <ellipse cx="80" cy="108" rx="36" ry="5" fill={G2} />
      <path d="M80 14 C52 14 44 36 44 58 C44 72 38 80 30 88 H130 C122 80 116 72 116 58 C116 36 108 14 80 14 Z" fill={B} />
      <path d="M80 14 C108 14 116 36 116 58 C116 72 122 80 130 88 H80 Z" fill={D} />
      <rect x="26" y="84" width="108" height="10" rx="5" fill={D} />
      <path d="M68 98 a12 12 0 0 0 24 0 Z" fill={A} />
      <circle cx="80" cy="12" r="6" fill={M} />
      <path d="M58 40 C60 30 66 24 74 22" fill="none" stroke={W} strokeWidth="4" strokeLinecap="round" opacity="0.6" />
      <path d="M22 40 a26 26 0 0 0 -4 20" fill="none" stroke={M} strokeWidth="4" strokeLinecap="round" />
      <path d="M138 40 a26 26 0 0 1 4 20" fill="none" stroke={M} strokeWidth="4" strokeLinecap="round" />
    </g>
  ),
  users: (
    <g>
      <ellipse cx="80" cy="108" rx="52" ry="5" fill={G2} />
      <circle cx="108" cy="42" r="17" fill={M} />
      <path d="M78 100 V88 a30 30 0 0 1 30 -30 a30 30 0 0 1 30 30 V100 Z" fill={M} />
      <circle cx="62" cy="40" r="20" fill={B} />
      <path d="M26 104 V88 a36 36 0 0 1 36 -34 a36 36 0 0 1 36 34 V104 Z" fill={B} />
      <path d="M62 54 a36 36 0 0 1 36 34 V104 H62 Z" fill={D} />
      <circle cx="62" cy="40" r="20" fill={B} />
      <path d="M62 20 a20 20 0 0 1 0 40 Z" fill={D} opacity="0.35" />
      <circle cx="132" cy="22" r="5" fill={A} />
    </g>
  ),
}

export function EmptyArt({ kind = 'box', size = 140 }) {
  const art = EMPTY[kind] || EMPTY.box
  return (
    <svg
      viewBox="0 0 160 120"
      width={size}
      height={(size * 120) / 160}
      aria-hidden="true"
      focusable="false"
    >
      {art}
    </svg>
  )
}
