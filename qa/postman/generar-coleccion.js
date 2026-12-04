// Genera pedidos.postman_collection.json y local.postman_environment.json.
// Uso: node generar-coleccion.js
// La colección es el artefacto que se ejecuta; este script solo evita editar JSON a mano.
const fs = require('fs');
const path = require('path');

const L = "const J=()=>{try{return pm.response.json()}catch(e){return {}}};" +
  "const LIST=(j)=>{pm.expect(j).to.be.an('array');return j;};" +
  "const UP=(it)=>Number(it.unitPrice);";
const st = (c, extra = '') => `${L}pm.test('status ${c}',()=>pm.response.to.have.status(${c}));${extra}`;
const err = (c) => `pm.test('formato de error',()=>{const j=J();pm.expect(j.status).to.eql(${c});pm.expect(j).to.have.property('message');pm.expect(j).to.have.property('path');});`;
const bad = `${L}pm.test('404 no enrutada',()=>pm.response.to.have.status(404));`;
const set = (v, expr) => `pm.collectionVariables.set('${v}',${expr});`;

const R = (name, method, url, o = {}) => {
  const header = [];
  if (o.auth) header.push({ key: 'Authorization', value: o.auth });
  if (o.body) header.push({ key: 'Content-Type', value: 'application/json' });
  (o.headers || []).forEach(h => header.push(h));
  const events = [];
  if (o.pre) events.push({ listen: 'prerequest', script: { type: 'text/javascript', exec: [o.pre] } });
  events.push({ listen: 'test', script: { type: 'text/javascript', exec: [o.test] } });
  const q = url.includes('?') ? url.split('?')[1].split('&').map(x => ({ key: x.split('=')[0], value: x.split('=')[1] })) : undefined;
  return {
    name, event: events,
    request: {
      method, header,
      body: o.body ? { mode: 'raw', raw: typeof o.body === 'string' ? o.body : JSON.stringify(o.body, null, 2) } : undefined,
      url: { raw: '{{baseUrl}}' + url, host: ['{{baseUrl}}'], path: url.split('?')[0].split('/').filter(Boolean), query: q }
    }
  };
};

const A = (t) => 'Bearer {{' + t + '}}';
const user = (k) => ({ username: `qa_${k}_{{sfx}}`, password: `Pw-{{sfx}}-${k}1!`, name: `QA ${k}`, email: `qa_${k}_{{sfx}}@example.test`, phone: '+50760000000' });
const login = (k) => ({ username: `qa_${k}_{{sfx}}`, password: `Pw-{{sfx}}-${k}1!` });
const idv = (v) => set(v, 'J().id');
const reg = (name, k) => R(name, 'POST', '/api/auth/register', { body: user(k),
  test: st(201, `pm.test('userId y username',()=>{pm.expect(J()).to.have.property('userId');pm.expect(J().username).to.eql('qa_${k}_'+pm.collectionVariables.get('sfx'));});${set('user' + k.toUpperCase() + 'Id', 'J().userId')}`) });
const log = (name, k) => R(name, 'POST', '/api/auth/login', { body: login(k),
  test: st(200, `pm.test('token Bearer rol USER',()=>{const j=J();pm.expect(j.tokenType).to.eql('Bearer');pm.expect(j.role).to.eql('USER');pm.expect(j.expiresIn).to.be.above(0);});${set('token' + k.toUpperCase(), 'J().accessToken')}`) });
const prod = (name, n, price, k) => R(name, 'POST', '/api/products', { auth: A('tokenAdmin'), body: { name: `${n}-{{sfx}}`, description: 'producto de prueba QA', price },
  test: st(201, `${idv(k)}pm.test('precio',()=>pm.expect(Number(J().price)).to.eql(${price}));`) });
const order = (name, tk, items, k) => R(name, 'POST', '/api/orders', { auth: A(tk), body: { items }, test: st(201, idv(k)) });
const patchSt = (name, oid, status, code, tk, extra = '') => R(name, 'PATCH', `/api/orders/{{${oid}}}/status`, { auth: A(tk), body: { status }, test: st(code, extra) });

const f = [];
const folder = (name, item) => f.push({ name, item });

folder('0 Preparación y autenticación', [
  R('TC-03 Login admin (variables de entorno)', 'POST', '/api/auth/login', {
    pre: "if(!pm.collectionVariables.get('sfx')){pm.collectionVariables.set('sfx',String(Date.now()).slice(-9));}" +
      "pm.test('adminUsername/adminPassword definidos',()=>{pm.expect(pm.environment.get('adminUsername')).to.be.ok;pm.expect(pm.environment.get('adminPassword')).to.be.ok;});",
    body: '{"username":"{{adminUsername}}","password":"{{adminPassword}}"}',
    test: st(200, `pm.test('rol ADMIN',()=>{pm.expect(J().role).to.eql('ADMIN');pm.expect(J().tokenType).to.eql('Bearer');});${set('tokenAdmin', 'J().accessToken')}`) }),
  reg('TC-01 Registrar usuario A', 'a'),
  R('TC-04 Registrar username duplicado', 'POST', '/api/auth/register', { body: user('a'), test: st(409, err(409)) }),
  R('TC-06 Registro con campos faltantes', 'POST', '/api/auth/register', { body: { username: 'x_{{sfx}}' }, test: st(400, err(400)) }),
  log('TC-02 Login usuario A', 'a'),
  R('TC-07 Login con contraseña incorrecta', 'POST', '/api/auth/login', { body: { username: 'qa_a_{{sfx}}', password: 'incorrecta' }, test: st(401) }),
  reg('SETUP registrar usuario B', 'b'), log('SETUP login usuario B', 'b'),
  reg('SETUP registrar usuario C', 'c'), log('SETUP login usuario C', 'c'),
]);

folder('1 Productos', [
  prod('TC-36 ADMIN crea producto p1 (10.50)', 'P1', 10.5, 'p1'),
  prod('SETUP crear producto p2 (3.25)', 'P2', 3.25, 'p2'),
  prod('SETUP crear producto p3 (se desactivará)', 'P3', 7, 'p3'),
  R('TC-37 USER crea producto', 'POST', '/api/products', { auth: A('tokenA'), body: { name: 'x', description: 'x', price: 5 }, test: st(403, err(403)) }),
  R('TC-38 Producto con precio 0', 'POST', '/api/products', { auth: A('tokenAdmin'), body: { name: 'Cero', description: 'x', price: 0 }, test: st(400, err(400)) }),
  R('TC-41 USER lista productos activos', 'GET', '/api/products', { auth: A('tokenA'),
    test: st(200, "pm.test('contiene p1',()=>pm.expect(LIST(J()).map(p=>String(p.id))).to.include(String(pm.collectionVariables.get('p1'))));") }),
  R('TC-42 Consultar producto por id', 'GET', '/api/products/{{p1}}', { auth: A('tokenA'), test: st(200, "pm.test('id',()=>pm.expect(String(J().id)).to.eql(String(pm.collectionVariables.get('p1'))));") }),
  R('TC-43 Producto inexistente', 'GET', '/api/products/{{missingId}}', { auth: A('tokenA'), test: st(404, err(404)) }),
  R('TC-44 ADMIN actualiza producto p2', 'PUT', '/api/products/{{p2}}', { auth: A('tokenAdmin'), body: { name: 'P2-{{sfx}}', description: 'editado', price: 3.25 },
    test: st(200, "pm.test('descripción',()=>pm.expect(J().description).to.eql('editado'));") }),
  R('TC-46 ADMIN desactiva p3', 'PATCH', '/api/products/{{p3}}/deactivate', { auth: A('tokenAdmin'), test: st(204) }),
  R('TC-46b p3 ya no se lista a USER', 'GET', '/api/products', { auth: A('tokenA'),
    test: st(200, "pm.test('sin p3',()=>pm.expect(LIST(J()).map(p=>String(p.id))).to.not.include(String(pm.collectionVariables.get('p3'))));") }),
  R('TC-46c ADMIN con ?all=true ve p3', 'GET', '/api/products?all=true', { auth: A('tokenAdmin'),
    test: st(200, "pm.test('con p3',()=>pm.expect(LIST(J()).map(p=>String(p.id))).to.include(String(pm.collectionVariables.get('p3'))));") }),
]);

folder('2 Seguridad transversal', [
  R('TC-10 GET /api/users sin token', 'GET', '/api/users', { test: st(401) }),
  R('TC-11 GET /api/products sin token', 'GET', '/api/products', { test: st(401) }),
  R('TC-12 GET /api/orders sin token', 'GET', '/api/orders', { test: st(401) }),
  R('TC-14 Token malformado', 'GET', '/api/users', { auth: 'Bearer abc.def.ghi', test: st(401) }),
  R('TC-17 USER con X-User-Role falso', 'GET', '/api/users', { auth: A('tokenA'), headers: [{ key: 'X-User-Id', value: '1' }, { key: 'X-User-Role', value: 'ADMIN' }], test: st(403) }),
  R('TC-18 /internal/users/{id} vía Gateway', 'GET', '/internal/users/{{userAId}}', { auth: A('tokenAdmin'), test: bad }),
  R('TC-19 /internal/products/{id} vía Gateway', 'GET', '/internal/products/{{p1}}', { auth: A('tokenAdmin'), test: bad }),
  R('TC-20 POST /internal/notifications vía Gateway', 'POST', '/internal/notifications', { auth: A('tokenAdmin'), body: { userId: 1, orderId: 1, event: 'X', status: 'SENT' }, test: bad }),
]);

folder('3 Usuarios', [
  R('TC-24 ADMIN lista usuarios', 'GET', '/api/users', { auth: A('tokenAdmin'), test: st(200, "pm.test('lista',()=>pm.expect(LIST(J()).length).to.be.above(0));") }),
  R('TC-25 USER lista usuarios', 'GET', '/api/users', { auth: A('tokenA'), test: st(403, err(403)) }),
  R('TC-26 USER consulta su perfil', 'GET', '/api/users/{{userAId}}', { auth: A('tokenA'), test: st(200, "pm.test('sin password',()=>pm.expect(J()).to.not.have.property('password'));") }),
  R('TC-27 USER consulta perfil ajeno', 'GET', '/api/users/{{userBId}}', { auth: A('tokenA'), test: st(403, err(403)) }),
  R('TC-29 USER actualiza su perfil', 'PUT', '/api/users/{{userAId}}', { auth: A('tokenA'), body: { name: 'QA a editado', email: 'qa_a_{{sfx}}@example.test', phone: '+50761111111' },
    test: st(200, "pm.test('nombre',()=>pm.expect(J().name).to.eql('QA a editado'));") }),
  R('TC-31 Usuario inexistente', 'GET', '/api/users/{{missingId}}', { auth: A('tokenAdmin'), test: st(404, err(404)) }),
  R('TC-33 ADMIN desactiva usuario C', 'PATCH', '/api/users/{{userCId}}/deactivate', { auth: A('tokenAdmin'), test: st(204) }),
  R('TC-34 Usuario desactivado no inicia sesión', 'POST', '/api/auth/login', { body: login('c'), test: st(401) }),
]);

folder('4 Pedidos', [
  R('TC-49 USER crea pedido válido', 'POST', '/api/orders', { auth: A('tokenA'), body: '{"items":[{"productId":{{p1}},"quantity":2},{"productId":{{p2}},"quantity":1}]}',
    test: st(201, `${idv('oA')}const j=J();pm.test('CREATED',()=>pm.expect(j.status).to.eql('CREATED'));pm.test('ítems y unit_price',()=>{pm.expect(j.items).to.have.lengthOf(2);pm.expect(j.items.map(UP).sort((x,y)=>x-y)).to.eql([3.25,10.5]);});pm.test('total 24.25',()=>pm.expect(Number(j.total)).to.eql(24.25));`) }),
  order('SETUP USER B crea pedido', 'tokenB', [{ productId: '{{p2}}', quantity: 1 }], 'oB'),
  R('TC-50 Pedido sin ítems (RN-04)', 'POST', '/api/orders', { auth: A('tokenA'), body: '{"items":[]}', test: st(400, err(400)) }),
  R('TC-52 Cantidad 0', 'POST', '/api/orders', { auth: A('tokenA'), body: '{"items":[{"productId":{{p1}},"quantity":0}]}', test: st(400, err(400)) }),
  R('TC-54 Producto inexistente', 'POST', '/api/orders', { auth: A('tokenA'), body: '{"items":[{"productId":{{missingId}},"quantity":1}]}', test: st(400, err(400)) }),
  R('TC-55 Producto desactivado', 'POST', '/api/orders', { auth: A('tokenA'), body: '{"items":[{"productId":{{p3}},"quantity":1}]}', test: st(400, err(400)) }),
  R('TC-57 Crear pedido sin token', 'POST', '/api/orders', { body: '{"items":[{"productId":{{p1}},"quantity":1}]}', test: st(401) }),
  R('TC-58 USER lista solo sus pedidos', 'GET', '/api/orders', { auth: A('tokenA'),
    test: st(200, "const ids=LIST(J()).map(o=>String(o.id));pm.test('incluye el propio y no el ajeno',()=>{pm.expect(ids).to.include(String(pm.collectionVariables.get('oA')));pm.expect(ids).to.not.include(String(pm.collectionVariables.get('oB')));});") }),
  R('TC-59 ADMIN lista todos', 'GET', '/api/orders', { auth: A('tokenAdmin'),
    test: st(200, "const ids=LIST(J()).map(o=>String(o.id));pm.test('incluye ambos',()=>{pm.expect(ids).to.include(String(pm.collectionVariables.get('oA')));pm.expect(ids).to.include(String(pm.collectionVariables.get('oB')));});") }),
  R('TC-60 USER consulta su pedido', 'GET', '/api/orders/{{oA}}', { auth: A('tokenA'),
    test: st(200, "pm.test('detalle',()=>{pm.expect(J().items).to.have.lengthOf(2);pm.expect(J()).to.have.property('total');});") }),
  R('TC-61 USER consulta pedido de otro', 'GET', '/api/orders/{{oB}}', { auth: A('tokenA'), test: st(403, err(403)) }),
  R('TC-63 Pedido inexistente', 'GET', '/api/orders/{{missingId}}', { auth: A('tokenAdmin'), test: st(404, err(404)) }),
]);

const poll = "const n77=Number(pm.collectionVariables.get('n77')||0);const lst=LIST(J());const found=lst.some(n=>String(n.orderId)===String(pm.collectionVariables.get('oA')));" +
  "if(!found&&n77<6){pm.collectionVariables.set('n77',n77+1);postman.setNextRequest(pm.info.requestName);}" +
  "pm.test('notificación de creación SENT',()=>{pm.expect(found).to.be.true;pm.expect(lst.some(n=>n.status==='SENT')).to.be.true;});";

folder('5 Estados del pedido', [
  patchSt('TC-65 USER cambia el estado (RN-06)', 'oA', 'CONFIRMED', 403, 'tokenA', err(403)),
  patchSt('TC-69 CREATED a SHIPPED', 'oA', 'SHIPPED', 409, 'tokenAdmin', err(409)),
  patchSt('TC-75 Estado inexistente', 'oA', 'FOO', 400, 'tokenAdmin', err(400)),
  patchSt('TC-66a CREATED a CONFIRMED', 'oA', 'CONFIRMED', 200, 'tokenAdmin', "pm.test('CONFIRMED',()=>pm.expect(J().status).to.eql('CONFIRMED'));"),
  patchSt('TC-66b CONFIRMED a SHIPPED', 'oA', 'SHIPPED', 200, 'tokenAdmin', "pm.test('SHIPPED',()=>pm.expect(J().status).to.eql('SHIPPED'));"),
  patchSt('TC-66c SHIPPED a DELIVERED', 'oA', 'DELIVERED', 200, 'tokenAdmin', "pm.test('DELIVERED',()=>pm.expect(J().status).to.eql('DELIVERED'));"),
  order('SETUP pedido a cancelar', 'tokenA', [{ productId: '{{p2}}', quantity: 1 }], 'oC'),
  patchSt('SETUP cancelar (CREATED a CANCELLED)', 'oC', 'CANCELLED', 200, 'tokenAdmin', "pm.test('CANCELLED',()=>pm.expect(J().status).to.eql('CANCELLED'));"),
  patchSt('TC-73 CANCELLED a CONFIRMED', 'oC', 'CONFIRMED', 409, 'tokenAdmin', err(409)),
]);

folder('6 Notificaciones', [
  R('TC-77 Notificación al crear pedido (reintenta hasta 6 veces)', 'GET', '/api/notifications?orderId={{oA}}', { auth: A('tokenAdmin'),
    pre: "const t=Date.now();while(Date.now()-t<1000){}", test: st(200, poll) }),
  R('TC-79 USER consulta notificaciones', 'GET', '/api/notifications', { auth: A('tokenA'), test: st(403, err(403)) }),
]);

folder('7 Regresión de defectos (DEF-01..DEF-04)', [
  R('TC-85 ADMIN no puede desactivarse a sí mismo (DEF-01)', 'PATCH', '/api/users/{{adminId}}/deactivate', { auth: A('tokenAdmin'),
    pre: "const b=pm.collectionVariables.get('tokenAdmin').split('.')[1].replace(/-/g,'+').replace(/_/g,'/');pm.collectionVariables.set('adminId',JSON.parse(atob(b)).sub);",
    test: st(409, err(409)) }),
  R('TC-85b El admin sigue pudiendo iniciar sesión', 'POST', '/api/auth/login', { body: '{"username":"{{adminUsername}}","password":"{{adminPassword}}"}', test: st(200) }),
  R('TC-86 404 del Gateway con formato único (DEF-03)', 'GET', '/internal/users/1', { auth: A('tokenAdmin'), test: st(404, err(404)) }),
  R('TC-87 401 sin token con formato único (DEF-03)', 'GET', '/api/orders', { test: st(401, err(401)) }),
  R('TC-88 Usuario desactivado con token previo no crea pedidos (DEF-04)', 'POST', '/api/orders', { auth: A('tokenC'), body: '{"items":[{"productId":{{p1}},"quantity":1}]}', test: st(403, err(403)) }),
]);

const col = {
  info: { name: 'Pedidos - API v1 (QA)', schema: 'https://schema.getpostman.com/json/collection/v2.1.0/collection.json',
    description: 'Flujo feliz y negativos principales. Cada request lleva el ID TC-xx de qa/PLAN_DE_PRUEBAS.md. Requiere adminUsername/adminPassword en el environment (ver README).' },
  item: f,
};
const env = {
  id: 'pedidos-local', name: 'Pedidos - local', _postman_variable_scope: 'environment',
  values: [
    { key: 'baseUrl', value: 'http://localhost:8080', enabled: true },
    { key: 'mailpitUrl', value: 'http://localhost:8025', enabled: true },
    { key: 'missingId', value: '999999999', enabled: true },
    { key: 'adminUsername', value: '', enabled: true, type: 'secret' },
    { key: 'adminPassword', value: '', enabled: true, type: 'secret' },
  ],
};
const d = __dirname;
fs.writeFileSync(path.join(d, 'pedidos.postman_collection.json'), JSON.stringify(col, null, 2) + '\n');
fs.writeFileSync(path.join(d, 'local.postman_environment.json'), JSON.stringify(env, null, 2) + '\n');
let n = 0; f.forEach(x => x.item.forEach(i => { if (/^TC-/.test(i.name)) n++; }));
console.log('requests TC:', n);
