/* =====================================================================
   MivoraShop — API Client & Shared UI Helpers
   ===================================================================== */

const state = {
    user: null,
    categories: [],
    cartCount: 0,
    lastOrder: null
};

async function api(path, options = {}) {
    const headers = Object.assign({}, options.headers || {});
    if (!(options.body instanceof FormData) && options.body && !headers['Content-Type']) {
        headers['Content-Type'] = 'application/json';
    }
    const res = await fetch('/api' + path, {
        credentials: 'same-origin',
        ...options,
        headers
    });
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = text; }

    if (!res.ok) {
        const msg = (data && (data.message || data.error)) || `Request failed (${res.status})`;
        const err = new Error(msg);
        err.status = res.status;
        err.data = data;
        throw err;
    }
    return data;
}

function esc(value) {
    return String(value ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function money(value) {
    return '₹' + Number(value || 0).toLocaleString('en-IN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

function formatDate(iso) {
    if (!iso) return '—';
    try {
        return new Date(iso).toLocaleString('en-IN', {
            day: '2-digit', month: 'short', year: 'numeric',
            hour: '2-digit', minute: '2-digit'
        });
    } catch { return iso; }
}

function badge(status) {
    const s = String(status || '').toUpperCase();
    const cls = s.toLowerCase();
    return `<span class="badge badge-${esc(cls)}">${esc(s.replace(/_/g, ' '))}</span>`;
}

function toast(message, type = 'info') {
    const stack = document.getElementById('toastStack');
    if (!stack) return;
    const el = document.createElement('div');
    el.className = 'toast ' + (type === 'error' ? 'error' : (type === 'success' ? 'success' : ''));
    el.textContent = message;
    stack.appendChild(el);
    setTimeout(() => {
        el.style.opacity = '0';
        el.style.transition = 'opacity 0.25s';
        setTimeout(() => el.remove(), 260);
    }, 3600);
}

function openModal(html) {
    const root = document.getElementById('modalRoot');
    document.getElementById('modalCard').innerHTML = html;
    root.classList.remove('hidden');
}

function closeModal() {
    document.getElementById('modalRoot').classList.add('hidden');
    document.getElementById('modalCard').innerHTML = '';
}

function appEl() { return document.getElementById('app'); }

function showLoading() {
    appEl().innerHTML = `<div class="loading-state"><div class="spinner"></div><p>Loading…</p></div>`;
}

function renderCatIcon(iconKey) {
    const icons = {
        'sparkles': '✦', 'circle-dot': '◎', 'link': '∞', 'gem': '◆',
        'heart': '♥', 'crown': '♛', 'utensils': '⑂', 'soup': '◒',
        'spoon': '🥄', 'wrench': '⚙', 'home': '⌂', 'box': '▣'
    };
    return icons[iconKey] || '◈';
}

function productCardHtml(p) {
    const sellPrice = Number(p.effectivePrice ?? p.discountedPrice ?? p.price ?? 0);
    const comparePrice = Number(p.originalPrice && Number(p.originalPrice) > sellPrice
        ? p.originalPrice
        : (p.discountedPrice && Number(p.price) > sellPrice ? p.price : 0));
    const discount = comparePrice > sellPrice
        ? Math.round((1 - sellPrice / comparePrice) * 100) : 0;
    const inStock = Number(p.stock || 0) > 0;
    return `
    <article class="product-card">
        <div class="product-img-wrap" onclick="navigate('#/product/${p.id}')">
            <img src="${esc(p.imageUrl || '/images/products/default-product.svg')}" alt="${esc(p.name)}" loading="lazy">
            ${discount > 0 ? `<span class="discount-badge">${discount}% OFF</span>` : ''}
            <span class="stock-badge ${inStock ? '' : 'out'}">${inStock ? `In Stock (${p.stock})` : 'Out of Stock'}</span>
        </div>
        <div class="product-body">
            <span class="product-cat">${esc(p.categoryName)}</span>
            <h3 class="product-name" onclick="navigate('#/product/${p.id}')">${esc(p.name)}</h3>
            <div class="product-seller">by ${esc(p.shopName)}</div>
            <div class="product-price-row">
                <span class="price-now">${money(sellPrice)}</span>
                ${discount > 0 ? `<span class="price-old">${money(comparePrice)}</span>` : ''}
            </div>
            <div class="product-actions">
                <button class="btn btn-primary btn-sm" ${inStock ? '' : 'disabled'} onclick="quickAddToCart(${p.id})">
                    ${inStock ? 'Add to Cart' : 'Unavailable'}
                </button>
                <button class="btn btn-outline btn-sm" onclick="navigate('#/product/${p.id}')">View</button>
            </div>
        </div>
    </article>`;
}

function makeIdempotencyKey() {
    return 'ord-' + Date.now() + '-' + Math.random().toString(36).slice(2, 10);
}
