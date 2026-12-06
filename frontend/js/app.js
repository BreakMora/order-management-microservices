const API_BASE = 'http://localhost:8080/api';

let token = localStorage.getItem('jwtToken') || '';
let currentUser = null;

function $id(id) { return document.getElementById(id); }

// ========== API HELPER ==========
async function request(path, options = {}) {
    const headers = {
        'Content-Type': 'application/json',
        ...(options.headers || {})
    };
    if (token) headers.Authorization = 'Bearer ' + token;

    const res = await fetch(API_BASE + path, {
        ...options,
        headers
    });

    if (res.status === 401) {
        logout();
        throw new Error('Sesión expirada');
    }

    const contentType = res.headers.get('content-type') || '';
    let data;
    if (contentType.includes('application/json')) {
        data = await res.json();
    } else {
        data = await res.text();
    }

    if (!res.ok) {
        const err = new Error(data.message || data.error || 'Error en la petición');
        err.status = res.status;
        err.data = data;
        throw err;
    }
    return data;
}

function showError(elementId, msg) {
    const el = $id(elementId);
    if (el) el.textContent = msg;
}

function clearError(elementId) {
    const el = $id(elementId);
    if (el) el.textContent = '';
}

// ========== AUTH ==========
function showTab(tab) {
    $id('tab-login').style.display = tab === 'login' ? 'block' : 'none';
    $id('tab-register').style.display = tab === 'register' ? 'block' : 'none';
    clearError('login-error');
    clearError('register-error');
}

async function handleLogin(e) {
    e.preventDefault();
    const username = $id('login-username').value;
    const password = $id('login-password').value;
    clearError('login-error');
    try {
        const data = await request('/auth/login', {
            method: 'POST',
            body: JSON.stringify({ username, password })
        });
        token = data.accessToken;
        currentUser = { username, role: data.role };
        localStorage.setItem('jwtToken', token);
        localStorage.setItem('currentUser', JSON.stringify(currentUser));
        $id('auth-section').classList.remove('active');
        $id('dashboard-section').style.display = 'block';
        initDashboard();
    } catch (err) {
        showError('login-error', err.message);
    }
}

async function handleRegister(e) {
    e.preventDefault();
    const payload = {
        username: $id('reg-username').value,
        password: $id('reg-password').value,
        name: $id('reg-name').value,
        email: $id('reg-email').value,
        phone: $id('reg-phone').value || null
    };
    clearError('register-error');
    try {
        await request('/auth/register', {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        showError('register-error', '');
        alert('Cuenta creada. Ahora inicia sesión.');
        showTab('login');
    } catch (err) {
        showError('register-error', err.message);
    }
}

function logout() {
    token = '';
    currentUser = null;
    localStorage.removeItem('jwtToken');
    localStorage.removeItem('currentUser');
    $id('dashboard-section').style.display = 'none';
    $id('auth-section').classList.add('active');
    showTab('login');
}

function initDashboard() {
    const user = JSON.parse(localStorage.getItem('currentUser') || '{}');
    $id('nav-user').textContent = user.username || 'Usuario';
    $id('home-user-name').textContent = user.fullName || user.username || 'Usuario';

    const isAdmin = user.role === 'ADMIN';
    $id('menu-users').style.display = isAdmin ? 'list-item' : 'none';
    $id('menu-notifications').style.display = isAdmin ? 'list-item' : 'none';
    $id('btn-add-product').style.display = isAdmin ? 'inline-block' : 'none';

    showView('home');
    loadProducts();
    loadOrders();
    if (isAdmin) {
        loadUsers();
        loadNotifications();
    }
}

function showView(name) {
    document.querySelectorAll('.view').forEach(v => v.style.display = 'none');
    document.querySelectorAll('.nav-link').forEach(l => l.classList.remove('active'));
    const btn = Array.from(document.querySelectorAll('.nav-link')).find(l => l.textContent.trim().toLowerCase().includes(name));
    if (btn) btn.classList.add('active');

    const view = $id('view-' + name);
    if (view) view.style.display = 'block';
}

// ========== PRODUCTS ==========
async function loadProducts() {
    try {
        const products = await request('/products');
        allProducts = products;
        const tbody = $id('products-tbody');
        tbody.innerHTML = '';
        products.forEach(p => {
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td>${p.id}</td>
                <td>${p.name}</td>
                <td>${p.description || '-'}</td>
                <td>$${Number(p.price).toFixed(2)}</td>
                <td><span class="badge ${p.active ? 'bg-success' : 'bg-danger'}">${p.active ? 'Activo' : 'Inactivo'}</span></td>
                <td>
                    <button class="btn btn-outline btn-sm" onclick="editProduct(${p.id}, '${escapeHtml(p.name)}', '${escapeHtml(p.description||'')}', ${p.price}, ${p.active})">Editar</button>
                </td>
            `;
            tbody.appendChild(tr);
        });
        clearError('product-error');

        // Llenar selects de orden
        const selects = document.querySelectorAll('.order-product-select');
        selects.forEach(sel => {
            sel.innerHTML = products.map(p => `<option value="${p.id}">${p.name} - $${Number(p.price).toFixed(2)}</option>`).join('');
        });
        updateOrderTotal();
    } catch (err) {
        showError('product-error', 'No se pudieron cargar los productos: ' + err.message);
    }
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function showProductForm() {
    $id('product-form-wrap').style.display = 'block';
    $id('product-form-title').textContent = 'Crear Producto';
    $id('product-form').reset();
    $id('product-id').value = '';
    $id('product-name').focus();
}

function hideProductForm() {
    $id('product-form-wrap').style.display = 'none';
    clearError('product-error');
}

async function saveProduct(e) {
    e.preventDefault();
    const id = $id('product-id').value;
    const payload = {
        name: $id('product-name').value,
        description: $id('product-desc').value,
        price: parseFloat($id('product-price').value)
    };
    clearError('product-error');
    try {
        if (id) {
            await request('/products/' + id, {
                method: 'PUT',
                body: JSON.stringify(payload)
            });
        } else {
            await request('/products', {
                method: 'POST',
                body: JSON.stringify(payload)
            });
        }
        hideProductForm();
        loadProducts();
    } catch (err) {
        showError('product-error', err.message || 'Error guardando producto');
    }
}

window.editProduct = function(id, name, desc, price, active) {
    $id('product-form-wrap').style.display = 'block';
    $id('product-form-title').textContent = 'Editar Producto';
    $id('product-id').value = id;
    $id('product-name').value = name;
    $id('product-desc').value = desc;
    $id('product-price').value = price;
};

// ========== ORDERS ==========
let allProducts = [];

async function loadOrders() {
    try {
        const orders = await request('/orders');
        const tbody = $id('orders-tbody');
        tbody.innerHTML = '';
        orders.forEach(o => {
            const itemsHtml = o.items.map(i => {
                const p = allProducts.find(prod => prod.id === i.productId);
                const name = p ? p.name : 'Producto #' + i.productId;
                return name + ' x' + i.quantity;
            }).join(', ');
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td>#${o.id}</td>
                <td><span class="badge bg-primary">${o.status}</span></td>
                <td>$${Number(o.total || 0).toFixed(2)}</td>
                <td>${new Date(o.createdAt).toLocaleDateString()}</td>
                <td title="${itemsHtml}">${itemsHtml}</td>
                <td>
                    ${(o.status === 'CREATED' || o.status === 'CONFIRMED')
                        ? `<button class="btn btn-danger btn-sm" onclick="cancelOrder(${o.id})">Cancelar</button>`
                        : '-'}
                </td>
            `;
            tbody.appendChild(tr);
        });
        clearError('orders-error');
    } catch (err) {
        showError('orders-error', 'No se pudieron cargar los pedidos: ' + err.message);
    }
}

async function cancelOrder(id) {
    if (!confirm('¿Estás seguro de cancelar este pedido?')) return;
    try {
        await request('/orders/' + id + '/status', {
            method: 'PATCH',
            body: JSON.stringify({ status: 'CANCELLED' })
        });
        loadOrders();
    } catch (err) {
        alert('No se pudo cancelar: ' + err.message);
    }
}

async function showOrderForm() {
    if (allProducts.length === 0) {
        await loadProducts();
    }
    $id('order-form-wrap').style.display = 'block';
    $id('order-items-container').innerHTML = '';
    addOrderItem();
    updateOrderTotal();
}

function hideOrderForm() {
    $id('order-form-wrap').style.display = 'none';
    clearError('orders-error');
}

function addOrderItem() {
    const container = $id('order-items-container');
    const row = document.createElement('div');
    row.className = 'order-item-row';
    const optionsHtml = allProducts.map(p => `<option value="${p.id}" data-price="${p.price}">${p.name} - $${Number(p.price).toFixed(2)}</option>`).join('');
    row.innerHTML = `
        <select class="order-product-select" required>${optionsHtml}</select>
        <input type="number" class="order-qty" min="1" value="1" required>
        <button type="button" class="btn btn-danger" onclick="removeOrderItem(this)">-</button>
    `;
    container.appendChild(row);
    row.querySelector('.order-qty').addEventListener('input', updateOrderTotal);
    row.querySelector('.order-product-select').addEventListener('change', updateOrderTotal);
}

function removeOrderItem(btn) {
    const container = $id('order-items-container');
    if (container.children.length > 1) {
        btn.closest('.order-item-row').remove();
        updateOrderTotal();
    } else {
        alert('Debe haber al menos un producto');
    }
}

function updateOrderTotal() {
    let total = 0;
    document.querySelectorAll('.order-item-row').forEach(row => {
        const select = row.querySelector('.order-product-select');
        const qty = parseInt(row.querySelector('.order-qty').value) || 1;
        const selected = select.options[select.selectedIndex];
        if (selected.value) {
            const price = parseFloat(selected.dataset.price || 0);
            total += price * qty;
        }
    });
    $id('order-total').textContent = total.toFixed(2);
}

async function createOrder(e) {
    e.preventDefault();
    const items = [];
    document.querySelectorAll('.order-item-row').forEach(row => {
        const select = row.querySelector('.order-product-select');
        const qty = parseInt(row.querySelector('.order-qty').value);
        items.push({
            productId: parseInt(select.value),
            quantity: qty
        });
    });
    clearError('orders-error');
    try {
        await request('/orders', {
            method: 'POST',
            body: JSON.stringify({ items })
        });
        hideOrderForm();
        loadOrders();
    } catch (err) {
        showError('orders-error', err.message || 'Error creando pedido');
    }
}

// ========== USERS (ADMIN) ==========
async function loadUsers() {
    try {
        const users = await request('/users');
        const tbody = $id('users-tbody');
        tbody.innerHTML = '';
        users.forEach(u => {
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td>${u.id}</td>
                <td>${escapeHtml(u.name)}</td>
                <td>${escapeHtml(u.email || '-')}</td>
                <td>${escapeHtml(u.phone || '-')}</td>
                <td><span class="badge ${u.active ? 'bg-success' : 'bg-danger'}">${u.active ? 'Activo' : 'Inactivo'}</span></td>
                <td>
                    ${u.active
                        ? `<button class="btn btn-danger btn-sm" onclick="deactivateUser(${u.id})">Desactivar</button>`
                        : '-'}
                </td>
            `;
            tbody.appendChild(tr);
        });
        clearError('users-error');
    } catch (err) {
        showError('users-error', 'No se pudieron cargar los usuarios: ' + err.message);
    }
}

async function deactivateUser(id) {
    if (!confirm('¿Desactivar este usuario?')) return;
    try {
        await request('/users/' + id + '/deactivate', { method: 'PATCH' });
        loadUsers();
    } catch (err) {
        alert('No se pudo desactivar: ' + err.message);
    }
}

// ========== NOTIFICATIONS (ADMIN) ==========
async function loadNotifications() {
    try {
        const notifs = await request('/notifications');
        const tbody = $id('notifications-tbody');
        tbody.innerHTML = '';
        notifs.forEach(n => {
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td>${n.id}</td>
                <td>${n.userId || '-'}</td>
                <td>${n.orderId || '-'}</td>
                <td>${escapeHtml(n.event || '-')}</td>
                <td>${escapeHtml(n.orderStatus || '-')}</td>
                <td><span class="badge ${n.status === 'SENT' ? 'bg-success' : 'bg-danger'}">${n.status}</span></td>
                <td>${new Date(n.createdAt || n.created_at).toLocaleString()}</td>
            `;
            tbody.appendChild(tr);
        });
        clearError('notifications-error');
    } catch (err) {
        showError('notifications-error', 'No se pudieron cargar las notificaciones: ' + err.message);
    }
}

// ========== INIT ==========
document.addEventListener('DOMContentLoaded', () => {
    const savedToken = localStorage.getItem('jwtToken');
    const savedUser = localStorage.getItem('currentUser');
    if (savedToken && savedUser) {
        token = savedToken;
        currentUser = JSON.parse(savedUser);
        $id('auth-section').classList.remove('active');
        $id('dashboard-section').style.display = 'block';
        initDashboard();
    } else {
        $id('auth-section').classList.add('active');
    }
});