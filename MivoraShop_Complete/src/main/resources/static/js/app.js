/* =====================================================================
   MivoraShop — Hash Router, Navbar, Notifications & Bootstrap
   ===================================================================== */

function navigate(hash) {
    if (window.location.hash === hash) {
        route();
    } else {
        window.location.hash = hash;
    }
    window.scrollTo({ top: 0, behavior: 'smooth' });
    document.getElementById('navLinks')?.classList.remove('open');
    document.getElementById('notifDrawer')?.classList.add('hidden');
}

function toggleMobileNav() {
    document.getElementById('navLinks')?.classList.toggle('open');
}

function updateNavbar() {
    const linksEl = document.getElementById('navLinks');
    const actionsEl = document.getElementById('navActions');
    const u = state.user;
    const hash = window.location.hash || '#/';

    const nav = [['#/', 'Home'], ['#/products', 'Shop']];
    if (u?.role === 'CUSTOMER') {
        nav.push(['#/customer/dashboard', 'Dashboard'], ['#/orders', 'My Orders']);
    } else if (u?.role === 'SELLER') {
        nav.push(['#/seller/dashboard', 'Seller Studio'], ['#/seller/orders', 'Orders']);
    } else if (u?.role === 'ADMIN') {
        nav.push(['#/admin/dashboard', 'Admin Console'], ['#/admin/reports', 'Reports']);
    } else {
        nav.push(['#/login/seller', 'Sell'], ['#/admin/login', 'Admin']);
    }

    linksEl.innerHTML = nav.map(([href, label]) =>
        `<a href="${href}" class="${hash === href ? 'active' : ''}">${label}</a>`
    ).join('');

    if (u) {
        const unread = Number(u.unreadNotifications || 0);
        actionsEl.innerHTML = `
            ${u.role === 'CUSTOMER' ? `<button class="nav-pill" onclick="navigate('#/cart')">Cart <span class="pill-count">${state.cartCount}</span></button>` : ''}
            <button class="icon-btn" title="Notifications" onclick="toggleNotifications()">🔔${unread > 0 ? `<span class="dot">${unread}</span>` : ''}</button>
            <button class="nav-pill" onclick="logout()">Logout</button>
        `;
    } else {
        actionsEl.innerHTML = `
            <a class="nav-pill" href="#/login/customer">Sign In</a>
            <a class="nav-pill nav-pill-primary" href="#/register/customer">Register</a>
        `;
    }
}

async function refreshSession() {
    try {
        state.user = await api('/auth/me');
    } catch {
        state.user = null;
    }
    await refreshCartCount();
    updateNavbar();
}

async function refreshCartCount() {
    if (state.user?.role === 'CUSTOMER') {
        try {
            const c = await api('/cart');
            state.cartCount = c.totalItems || 0;
        } catch { state.cartCount = 0; }
    } else {
        state.cartCount = 0;
    }
}

async function quickAddToCart(productId, quantity = 1) {
    if (!state.user) {
        toast('Please sign in as a customer to add items to your cart.', 'error');
        navigate('#/login/customer');
        return false;
    }
    if (state.user.role !== 'CUSTOMER') {
        toast('Only customer accounts can add items to the shopping cart.', 'error');
        return false;
    }
    try {
        const c = await api('/cart/items', {
            method: 'POST',
            body: JSON.stringify({ productId, quantity })
        });
        state.cartCount = c.totalItems;
        updateNavbar();
        toast('Added to cart!', 'success');
        return true;
    } catch (err) {
        toast(err.message, 'error');
        return false;
    }
}

async function logout() {
    try { await api('/auth/logout', { method: 'POST' }); } catch {}
    state.user = null;
    state.cartCount = 0;
    updateNavbar();
    toast('You have been logged out.');
    navigate('#/');
}

async function toggleNotifications() {
    const drawer = document.getElementById('notifDrawer');
    if (!drawer) return;
    const willOpen = drawer.classList.contains('hidden');
    drawer.classList.toggle('hidden', !willOpen);
    if (!willOpen || !state.user) return;
    const listEl = document.getElementById('notifList');
    listEl.innerHTML = '<div class="loading-state" style="padding:20px;">Loading…</div>';
    try {
        const items = await api('/notifications');
        listEl.innerHTML = items.length ? items.map(n => `
            <div class="notif-item ${n.isRead ? '' : 'unread'}" onclick="markNotificationRead(${n.id})">
                <strong>${esc(n.title)}</strong>
                <p>${esc(n.message)}</p>
                <small>${formatDate(n.createdAt)}</small>
            </div>
        `).join('') : `<p class="muted" style="padding:20px;text-align:center;">No notifications yet.</p>`;
    } catch (err) {
        listEl.innerHTML = `<p class="muted" style="padding:20px;">${esc(err.message)}</p>`;
    }
}

async function markNotificationRead(id) {
    await api(`/notifications/${id}/read`, { method: 'POST' });
    await refreshSession();
    toggleNotifications();
    toggleNotifications();
}

async function markAllNotificationsRead() {
    await api('/notifications/read-all', { method: 'POST' });
    if (state.user) state.user.unreadNotifications = 0;
    updateNavbar();
    document.getElementById('notifDrawer')?.classList.add('hidden');
    toast('All notifications marked read.');
}

async function route() {
    const raw = window.location.hash || '#/';
    const [pathPart, queryPart] = raw.slice(1).split('?');
    const path = pathPart || '/';
    const params = new URLSearchParams(queryPart || '');
    updateNavbar();

    try {
        if (path === '/' || path === '/home') return await renderHome();
        if (path === '/products') return await renderProducts(params);
        if (path.startsWith('/product/')) return await renderProductDetail(path.split('/')[2]);

        // Auth routes
        if (path === '/login/customer') return renderLoginView('CUSTOMER');
        if (path === '/register/customer') return renderCustomerRegister();
        if (path === '/login/seller') return renderLoginView('SELLER');
        if (path === '/register/seller') return renderSellerRegister();
        if (path === '/admin/login') return renderLoginView('ADMIN');

        // Customer routes
        if (path === '/customer/dashboard') return await renderCustomerDashboard();
        if (path === '/cart') return await renderCart();
        if (path === '/checkout') return await renderCheckout();
        if (path.startsWith('/payment/')) return await renderPayment(path.split('/')[2]);
        if (path.startsWith('/order-confirmation/')) return await renderOrderConfirmation(path.split('/')[2]);
        if (path === '/orders') return await renderCustomerOrders();
        if (path === '/profile') return await renderCustomerProfile();

        // Seller routes
        if (path === '/seller/dashboard') return await renderSellerDashboard();
        if (path === '/seller/products') return await renderSellerProducts();
        if (path === '/seller/products/add') return await renderSellerProductForm(null);
        if (path.startsWith('/seller/products/edit/')) return await renderSellerProductForm(path.split('/')[4]);
        if (path === '/seller/orders') return await renderSellerOrders();
        if (path === '/seller/earnings') return await renderSellerEarnings();
        if (path === '/seller/transactions') return await renderSellerTransactions();

        // Admin routes
        if (path === '/admin/dashboard') return await renderAdminDashboard();
        if (path === '/admin/customers') return await renderAdminCustomers();
        if (path === '/admin/sellers') return await renderAdminSellers();
        if (path === '/admin/products') return await renderAdminProducts();
        if (path === '/admin/orders') return await renderAdminOrders();
        if (path === '/admin/reports') return await renderAdminReports();

        appEl().innerHTML = `<div class="card empty-state"><h2>Page not found</h2><a class="btn btn-primary mt-2" href="#/">Return Home</a></div>`;
    } catch (err) {
        if (err.status === 401) {
            toast('Session expired. Please sign in again.', 'error');
            navigate('#/login/customer');
            return;
        }
        if (err.status === 403) {
            const backHref = state.user?.role === 'SELLER' ? '#/seller/dashboard'
                : state.user?.role === 'ADMIN' ? '#/admin/dashboard'
                : state.user?.role === 'CUSTOMER' ? '#/customer/dashboard' : '#/';
            appEl().innerHTML = `<div class="card empty-state"><h3>Access Restricted</h3><p class="muted">${esc(err.message)}</p><a class="btn btn-primary mt-2" href="${backHref}">Go to Dashboard</a></div>`;
            return;
        }
        console.error('Route error:', err);
        appEl().innerHTML = `<div class="card empty-state"><h3>Unable to Load Page</h3><p class="muted">${esc(err.message)}</p><a class="btn btn-primary mt-2" href="#/">Go Home</a></div>`;
    }
}

window.addEventListener('hashchange', route);
document.addEventListener('DOMContentLoaded', async () => {
    await refreshSession();
    await route();
});
