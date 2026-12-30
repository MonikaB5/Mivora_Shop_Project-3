/* =====================================================================
   MivoraShop — Customer Views
   Dashboard, Cart, Checkout, Payment Simulation & Demo QR,
   Order Confirmation, My Orders, Profile & Address Book CRUD
   ===================================================================== */

function customerSidebar(active) {
    const items = [
        ['#/customer/dashboard', 'Dashboard', 'dash'],
        ['#/cart', 'Shopping Cart', 'cart'],
        ['#/orders', 'My Orders', 'orders'],
        ['#/profile', 'Profile & Addresses', 'profile'],
        ['#/products', 'Continue Shopping', 'shop']
    ];
    return `
    <aside class="dash-sidebar">
        <div class="side-head">
            <small>Customer Account</small>
            <strong>${esc(state.user?.fullName || '')}</strong>
        </div>
        <nav class="side-nav">
            ${items.map(([href, label, key]) => `<a href="${href}" class="${active === key ? 'active' : ''}">${label}</a>`).join('')}
        </nav>
    </aside>`;
}

function requireCustomerGuard() {
    if (!state.user || state.user.role !== 'CUSTOMER') {
        navigate('#/login/customer');
        return false;
    }
    return true;
}

async function renderCustomerDashboard() {
    if (!requireCustomerGuard()) return;
    showLoading();
    const [stats, orders] = await Promise.all([
        api('/customer/dashboard'),
        api('/orders/my-orders')
    ]);
    const recent = orders.slice(0, 5);

    appEl().innerHTML = `
    <div class="dash-layout">
        ${customerSidebar('dash')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div>
                    <p class="eyebrow eyebrow-dark">WELCOME BACK</p>
                    <h2>${esc(state.user.fullName)}</h2>
                </div>
                <a class="btn btn-primary" href="#/products">Browse Products</a>
            </div>

            <div class="kpi-grid">
                <div class="kpi-card"><span>Total Orders</span><strong>${stats.totalOrders}</strong></div>
                <div class="kpi-card sky"><span>Active Orders</span><strong>${stats.activeOrders}</strong></div>
                <div class="kpi-card teal"><span>Completed Orders</span><strong>${stats.completedOrders}</strong></div>
                <div class="kpi-card navy"><span>Total Spent</span><strong>${money(stats.totalSpent)}</strong></div>
            </div>

            <div class="card">
                <div class="section-head" style="margin-bottom:12px;">
                    <h3 class="card-title" style="margin:0;">Recent Orders</h3>
                    <a class="link-btn" href="#/orders">View all →</a>
                </div>
                ${recent.length ? `
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr><th>Order ID</th><th>Date</th><th>Total</th><th>Payment</th><th>Status</th><th></th></tr></thead>
                        <tbody>
                            ${recent.map(o => `
                                <tr>
                                    <td><strong>${esc(o.orderNumber)}</strong></td>
                                    <td>${formatDate(o.createdAt)}</td>
                                    <td>${money(o.totalAmount)}</td>
                                    <td>${badge(o.paymentStatus)} <small class="muted">${esc(o.paymentMethod)}</small></td>
                                    <td>${badge(o.orderStatus)}</td>
                                    <td class="text-right"><a class="btn btn-outline btn-sm" href="#/orders">Details</a></td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>` : `<p class="muted">You haven't placed an order yet. Start exploring our 60+ curated products!</p>`}
            </div>
        </div>
    </div>`;
}

async function renderCart() {
    if (!requireCustomerGuard()) return;
    showLoading();
    const cart = await api('/cart');
    state.cartCount = cart.totalItems;
    updateNavbar();

    appEl().innerHTML = `
    <div class="dash-layout">
        ${customerSidebar('cart')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">SHOPPING BAG</p><h2>Your Cart (${cart.totalItems} items)</h2></div>
                ${cart.items.length ? `<button class="btn btn-outline btn-sm" onclick="clearWholeCart()">Clear Cart</button>` : ''}
            </div>

            ${cart.items.length ? `
            <div class="split-2">
                <div class="card">
                    ${cart.items.map(it => `
                        <div class="cart-row">
                            <img src="${esc(it.imageUrl || '/images/products/default-product.svg')}" alt="${esc(it.productName)}">
                            <div>
                                <a href="#/product/${it.productId}"><strong style="color:var(--navy);">${esc(it.productName)}</strong></a>
                                <div class="muted" style="font-size:12.5px;">${esc(it.categoryName)} · by ${esc(it.shopName)}</div>
                                <div style="font-weight:700;color:var(--royal);margin-top:4px;">${money(it.unitPrice)} <small class="muted">(${it.availableStock} left)</small></div>
                            </div>
                            <div class="qty-control">
                                <button onclick="changeCartQty(${it.id}, ${it.quantity - 1})">−</button>
                                <span>${it.quantity}</span>
                                <button onclick="changeCartQty(${it.id}, ${it.quantity + 1})">+</button>
                            </div>
                            <div style="text-align:right;">
                                <div style="font-weight:800;color:var(--navy);">${money(it.lineTotal)}</div>
                                <button class="link-btn" style="color:var(--danger);font-size:12px;margin-top:4px;" onclick="removeFromCart(${it.id})">Remove</button>
                            </div>
                        </div>
                    `).join('')}
                </div>
                <div class="card">
                    <h3 class="card-title">Order Summary</h3>
                    <div class="summary-row"><span>Subtotal (${cart.totalItems} items)</span><strong>${money(cart.subtotal)}</strong></div>
                    <div class="summary-row"><span>Delivery</span><strong style="color:var(--turkish);">FREE</strong></div>
                    <div class="summary-row total"><span>Total Payable</span><span>${money(cart.totalAmount)}</span></div>
                    <button class="btn btn-primary btn-full mt-2" onclick="navigate('#/checkout')">Proceed to Checkout →</button>
                    <a class="btn btn-outline btn-full mt-1" href="#/products">Continue Shopping</a>
                </div>
            </div>` : `
            <div class="card empty-state">
                <h3>Your shopping cart is empty</h3>
                <p>Add jewellery, kitchen utensils, or storage essentials priced under ₹1,000.</p>
                <a class="btn btn-primary mt-2" href="#/products">Shop Now</a>
            </div>`}
        </div>
    </div>`;
}

async function changeCartQty(itemId, nextQty) {
    if (nextQty < 1) { await removeFromCart(itemId); return; }
    try {
        await api('/cart/items/' + itemId, { method: 'PUT', body: JSON.stringify({ quantity: nextQty }) });
        await renderCart();
    } catch (err) { toast(err.message, 'error'); }
}

async function removeFromCart(itemId) {
    try {
        await api('/cart/items/' + itemId, { method: 'DELETE' });
        toast('Item removed from cart.');
        await renderCart();
    } catch (err) { toast(err.message, 'error'); }
}

async function clearWholeCart() {
    if (!confirm('Clear all items from your cart?')) return;
    await api('/cart', { method: 'DELETE' });
    await renderCart();
}

async function renderCheckout() {
    if (!requireCustomerGuard()) return;
    showLoading();
    const [cart, addresses] = await Promise.all([api('/cart'), api('/addresses')]);
    if (!cart.items.length) {
        toast('Your cart is empty.', 'error');
        navigate('#/cart');
        return;
    }
    const idemp = makeIdempotencyKey();

    appEl().innerHTML = `
    <div class="section-head">
        <div><p class="eyebrow eyebrow-dark">CHECKOUT</p><h2>Confirm Delivery &amp; Payment</h2></div>
        <a class="link-btn" href="#/cart">← Back to Cart</a>
    </div>

    <form class="split-2" onsubmit="submitCheckout(event)">
        <input type="hidden" name="idempotencyKey" value="${esc(idemp)}">
        <div style="display:flex;flex-direction:column;gap:20px;">
            <div class="card">
                <h3 class="card-title">1. Delivery Address</h3>
                ${addresses.length ? `
                    <div class="mb-2">
                        ${addresses.map((a, idx) => `
                            <label class="pay-option ${idx === 0 ? 'selected' : ''}" onclick="this.parentElement.querySelectorAll('.pay-option').forEach(x=>x.classList.remove('selected'));this.classList.add('selected');toggleNewAddr(false);">
                                <input type="radio" name="addressId" value="${a.id}" ${idx === 0 ? 'checked' : ''}>
                                <div><strong>${esc(a.recipientName)}</strong> (${esc(a.phone)}) ${a.isDefault ? '<span class="badge badge-confirmed">Default</span>' : ''}<div class="muted" style="font-size:13px;">${esc(a.formatted)}</div></div>
                            </label>
                        `).join('')}
                        <label class="pay-option" onclick="this.parentElement.querySelectorAll('.pay-option').forEach(x=>x.classList.remove('selected'));this.classList.add('selected');toggleNewAddr(true);">
                            <input type="radio" name="addressId" value="">
                            <div><strong>Use a different delivery address</strong><div class="muted" style="font-size:12.5px;">Enter address details below</div></div>
                        </label>
                    </div>
                ` : ''}
                <div id="newAddrFields" class="form-grid ${addresses.length ? 'hidden' : ''}">
                    <div class="field"><label>Recipient Name</label><input name="shippingName" value="${esc(state.user.fullName)}"></div>
                    <div class="field"><label>Phone Number</label><input name="shippingPhone" value="${esc(state.user.phone || '')}"></div>
                    <div class="field span-2"><label>Full Delivery Address</label><textarea name="shippingAddress">${esc(state.user.defaultAddress || '')}</textarea></div>
                </div>
                <div class="field mt-2"><label>Delivery Notes (Optional)</label><input name="notes" placeholder="Leave at security gate, call before delivery, etc."></div>
            </div>

            <div class="card">
                <h3 class="card-title">2. Select Payment Method</h3>
                <div class="sim-banner">ℹ Online &amp; QR payments on MivoraShop are <strong>SIMULATIONS</strong> for academic/demo purposes. No real money is ever charged.</div>
                <label class="pay-option selected" onclick="selectPayOption(this)">
                    <input type="radio" name="paymentMethod" value="COD" checked>
                    <div><strong>Cash on Delivery (COD)</strong><div class="muted" style="font-size:12.5px;">Pay with cash when your order arrives. Status starts as PENDING; seller credited after collection.</div></div>
                </label>
                <label class="pay-option" onclick="selectPayOption(this)">
                    <input type="radio" name="paymentMethod" value="SIMULATED_ONLINE">
                    <div><strong>Simulated Online Payment (Demo)</strong><div class="muted" style="font-size:12.5px;">Test instant success or failure on the next screen. No real card or UPI required.</div></div>
                </label>
                <label class="pay-option" onclick="selectPayOption(this)">
                    <input type="radio" name="paymentMethod" value="DEMO_QR">
                    <div><strong>Demo QR Payment Interface (Simulation)</strong><div class="muted" style="font-size:12.5px;">Scan-style mock QR confirmation screen for demonstrating UPI flows safely.</div></div>
                </label>
            </div>
        </div>

        <div class="card">
            <h3 class="card-title">Order Summary</h3>
            ${cart.items.map(it => `
                <div class="summary-row">
                    <span>${esc(it.productName)} × ${it.quantity}</span>
                    <strong>${money(it.lineTotal)}</strong>
                </div>
            `).join('')}
            <div class="summary-row"><span>Delivery</span><strong style="color:var(--turkish);">FREE</strong></div>
            <div class="summary-row total"><span>Total Amount</span><span>${money(cart.totalAmount)}</span></div>
            <div id="checkoutErr" class="mt-2"></div>
            <button id="placeOrderBtn" class="btn btn-primary btn-full mt-2" type="submit">Confirm &amp; Place Order</button>
        </div>
    </form>`;
}

function toggleNewAddr(show) {
    document.getElementById('newAddrFields')?.classList.toggle('hidden', !show);
}
function selectPayOption(label) {
    label.parentElement.querySelectorAll('.pay-option').forEach(x => x.classList.remove('selected'));
    label.classList.add('selected');
}

async function submitCheckout(e) {
    e.preventDefault();
    const btn = document.getElementById('placeOrderBtn');
    const errEl = document.getElementById('checkoutErr');
    errEl.innerHTML = '';
    const fd = new FormData(e.target);
    const addrId = fd.get('addressId');
    const payload = {
        addressId: addrId ? Number(addrId) : null,
        shippingName: fd.get('shippingName') || null,
        shippingPhone: fd.get('shippingPhone') || null,
        shippingAddress: fd.get('shippingAddress') || null,
        paymentMethod: fd.get('paymentMethod'),
        idempotencyKey: fd.get('idempotencyKey'),
        notes: fd.get('notes') || null
    };
    btn.disabled = true;
    btn.textContent = 'Processing…';
    try {
        const order = await api('/orders/checkout', { method: 'POST', body: JSON.stringify(payload) });
        state.lastOrder = order;
        state.cartCount = 0;
        updateNavbar();
        if (order.paymentMethod === 'COD') {
            navigate('#/order-confirmation/' + order.id);
        } else {
            navigate('#/payment/' + order.id);
        }
    } catch (err) {
        errEl.innerHTML = `<div class="form-error">${esc(err.message)}</div>`;
        btn.disabled = false;
        btn.textContent = 'Confirm & Place Order';
    }
}

async function renderPayment(orderId) {
    if (!requireCustomerGuard()) return;
    showLoading();
    const order = await api('/orders/' + orderId);
    const isQr = order.paymentMethod === 'DEMO_QR';

    appEl().innerHTML = `
    <div class="card" style="max-width:640px;margin:20px auto;">
        <p class="eyebrow eyebrow-dark">SIMULATED PAYMENT GATEWAY</p>
        <h2 style="margin:0 0 6px;color:var(--navy);">Complete Demo Payment</h2>
        <p class="muted" style="margin:0 0 18px;">Order <strong>${esc(order.orderNumber)}</strong> · Payable Amount: <strong style="color:var(--royal);">${money(order.totalAmount)}</strong></p>

        <div class="sim-banner">⚠ <strong>DEMO / SIMULATION ONLY:</strong> Do not enter real card, bank, or UPI details. No real money is transferred.</div>

        ${isQr ? `
        <div style="text-align:center;">
            <div class="qr-box">
                <svg viewBox="0 0 120 120" width="160" height="160">
                    <rect width="120" height="120" fill="#FFFFFF"/>
                    <rect x="6" y="6" width="32" height="32" fill="#071B3A"/><rect x="12" y="12" width="20" height="20" fill="#FFFFFF"/><rect x="16" y="16" width="12" height="12" fill="#123F8C"/>
                    <rect x="82" y="6" width="32" height="32" fill="#071B3A"/><rect x="88" y="12" width="20" height="20" fill="#FFFFFF"/><rect x="92" y="16" width="12" height="12" fill="#123F8C"/>
                    <rect x="6" y="82" width="32" height="32" fill="#071B3A"/><rect x="12" y="88" width="20" height="20" fill="#FFFFFF"/><rect x="16" y="92" width="12" height="12" fill="#123F8C"/>
                    <rect x="46" y="12" width="8" height="8" fill="#2563EB"/><rect x="60" y="12" width="12" height="8" fill="#071B3A"/>
                    <rect x="46" y="28" width="16" height="8" fill="#087E8B"/><rect x="68" y="28" width="8" height="16" fill="#071B3A"/>
                    <rect x="12" y="48" width="16" height="8" fill="#071B3A"/><rect x="34" y="48" width="12" height="12" fill="#2563EB"/>
                    <rect x="54" y="46" width="18" height="18" rx="4" fill="#123F8C"/><text x="63" y="59" text-anchor="middle" fill="#fff" font-size="10" font-weight="bold">M</text>
                    <rect x="80" y="48" width="14" height="8" fill="#087E8B"/><rect x="100" y="48" width="12" height="18" fill="#071B3A"/>
                    <rect x="46" y="72" width="10" height="10" fill="#071B3A"/><rect x="64" y="72" width="20" height="10" fill="#2563EB"/>
                    <rect x="46" y="90" width="24" height="8" fill="#071B3A"/><rect x="78" y="88" width="14" height="14" fill="#087E8B"/><rect x="98" y="90" width="14" height="22" fill="#071B3A"/>
                    <rect x="46" y="104" width="12" height="10" fill="#2563EB"/><rect x="64" y="106" width="28" height="8" fill="#071B3A"/>
                </svg>
            </div>
            <p class="muted" style="font-size:12.5px;">Mock UPI ID: <code>mivorashop.demo@sim</code> (Not a real UPI handle)</p>
        </div>` : `
        <div class="card" style="background:var(--bg);margin-bottom:18px;">
            <p style="margin:0;font-size:13.5px;"><strong>Payment Method:</strong> Simulated Online Checkout</p>
            <p style="margin:6px 0 0;font-size:13.5px;"><strong>Amount:</strong> ${money(order.totalAmount)}</p>
            <p style="margin:6px 0 0;font-size:12.5px;" class="muted">Click below to simulate how MivoraShop processes approved vs declined payments and credits sellers automatically (after 5% commission).</p>
        </div>`}

        <div id="payErr"></div>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;margin-top:20px;">
            <button class="btn btn-teal" onclick="runSimulatedPayment(${order.id}, 'SUCCESS', '${esc(order.paymentMethod)}')">✓ Simulate Payment Success</button>
            <button class="btn btn-danger" onclick="runSimulatedPayment(${order.id}, 'FAILED', '${esc(order.paymentMethod)}')">✗ Simulate Payment Failure</button>
        </div>
        <div class="text-right mt-2"><a class="link-btn" href="#/orders">Pay later from My Orders</a></div>
    </div>`;
}

async function runSimulatedPayment(orderId, outcome, method) {
    const errEl = document.getElementById('payErr');
    errEl.innerHTML = '';
    try {
        await api(`/payments/orders/${orderId}/simulate`, {
            method: 'POST',
            body: JSON.stringify({ outcome, method, gatewayNote: `User triggered ${outcome}` })
        });
        toast(outcome === 'SUCCESS' ? 'Simulated payment succeeded! Sellers credited.' : 'Simulated payment marked FAILED.', outcome === 'SUCCESS' ? 'success' : 'error');
        navigate('#/order-confirmation/' + orderId);
    } catch (err) {
        errEl.innerHTML = `<div class="form-error">${esc(err.message)}</div>`;
    }
}

async function renderOrderConfirmation(orderId) {
    if (!requireCustomerGuard()) return;
    showLoading();
    const o = await api('/orders/' + orderId);
    const failed = o.paymentStatus === 'FAILED';

    appEl().innerHTML = `
    <div class="card" style="max-width:760px;margin:20px auto;">
        <div style="text-align:center;margin-bottom:24px;">
            <div style="width:62px;height:62px;border-radius:50%;background:${failed ? 'var(--danger-bg)' : 'var(--success-bg)'};color:${failed ? 'var(--danger)' : 'var(--success)'};display:grid;place-items:center;font-size:28px;margin:0 auto 14px;">${failed ? '!' : '✓'}</div>
            <p class="eyebrow eyebrow-dark">ORDER ${esc(o.orderNumber)}</p>
            <h2 style="margin:0 0 8px;color:var(--navy);">${failed ? 'Payment Simulation Failed' : 'Thank You for Your Order!'}</h2>
            <p style="margin:0;color:var(--royal);font-weight:600;">${esc(o.confirmationMessage)}</p>
        </div>

        <div class="form-grid" style="background:var(--bg);padding:16px;border-radius:12px;margin-bottom:20px;">
            <div><small class="muted">Order Status</small><div>${badge(o.orderStatus)}</div></div>
            <div><small class="muted">Payment</small><div>${badge(o.paymentStatus)} · <strong>${esc(o.paymentMethod)}</strong></div></div>
            <div><small class="muted">Deliver To</small><div><strong>${esc(o.shippingName)}</strong> (${esc(o.shippingPhone)})</div><div class="muted" style="font-size:12.5px;">${esc(o.shippingAddress)}</div></div>
            <div><small class="muted">Total Amount</small><div style="font-size:20px;font-weight:800;color:var(--royal);">${money(o.totalAmount)}</div></div>
        </div>

        <div class="table-wrap">
            <table class="data-table">
                <thead><tr><th>Product</th><th>Seller</th><th>Qty</th><th>Price</th><th>Subtotal</th></tr></thead>
                <tbody>
                    ${o.items.map(i => `
                        <tr>
                            <td><strong>${esc(i.productName)}</strong></td>
                            <td>${esc(i.shopName)}</td>
                            <td>${i.quantity}</td>
                            <td>${money(i.unitPrice)}</td>
                            <td><strong>${money(i.lineTotal)}</strong></td>
                        </tr>
                    `).join('')}
                </tbody>
            </table>
        </div>

        <div style="display:flex;gap:12px;justify-content:center;margin-top:24px;flex-wrap:wrap;">
            ${failed ? `<a class="btn btn-primary" href="#/payment/${o.id}">Retry Simulated Payment</a>` : ''}
            <a class="btn btn-navy" href="#/orders">View My Orders</a>
            <a class="btn btn-outline" href="#/products">Continue Shopping</a>
        </div>
    </div>`;
}

async function renderCustomerOrders() {
    if (!requireCustomerGuard()) return;
    showLoading();
    const orders = await api('/orders/my-orders');

    appEl().innerHTML = `
    <div class="dash-layout">
        ${customerSidebar('orders')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">ORDER HISTORY</p><h2>My Orders (${orders.length})</h2></div>
            </div>
            ${orders.length ? orders.map(o => {
                const canCancel = ['PLACED','CONFIRMED','PROCESSING'].includes(o.orderStatus);
                const canEdit = ['PLACED','CONFIRMED'].includes(o.orderStatus);
                const canPay = o.paymentMethod !== 'COD' && o.paymentStatus !== 'PAID' && o.orderStatus !== 'CANCELLED';
                return `
                <div class="card">
                    <div class="section-head" style="margin-bottom:12px;">
                        <div>
                            <strong style="font-size:17px;color:var(--navy);">${esc(o.orderNumber)}</strong>
                            <span class="muted" style="font-size:12.5px;margin-left:8px;">${formatDate(o.createdAt)}</span>
                            <div style="margin-top:6px;display:flex;gap:8px;flex-wrap:wrap;">
                                ${badge(o.orderStatus)} ${badge(o.paymentStatus)} <span class="badge badge-inactive">${esc(o.paymentMethod)}</span>
                            </div>
                        </div>
                        <div style="text-align:right;">
                            <div style="font-size:20px;font-weight:800;color:var(--royal);">${money(o.totalAmount)}</div>
                            <div class="row-actions mt-1" style="justify-content:flex-end;">
                                ${canPay ? `<a class="btn btn-primary btn-sm" href="#/payment/${o.id}">Pay Now (Demo)</a>` : ''}
                                ${canEdit ? `<button class="btn btn-outline btn-sm" onclick="openEditShippingModal(${o.id}, '${esc(o.shippingName)}', '${esc(o.shippingPhone)}', '${esc(o.shippingAddress)}')">Edit Address</button>` : ''}
                                ${canCancel ? `<button class="btn btn-danger btn-sm" onclick="cancelOrder(${o.id})">Cancel</button>` : ''}
                            </div>
                        </div>
                    </div>
                    <p style="font-size:13px;color:var(--turkish);font-weight:600;margin:0 0 12px;">${esc(o.confirmationMessage)}</p>
                    <div class="table-wrap">
                        <table class="data-table">
                            <thead><tr><th>Item</th><th>Seller</th><th>Qty</th><th>Unit Price</th><th>Line Total</th><th>Item Status</th></tr></thead>
                            <tbody>
                                ${o.items.map(i => `
                                    <tr>
                                        <td><strong>${esc(i.productName)}</strong></td>
                                        <td>${esc(i.shopName)}</td>
                                        <td>${i.quantity}</td>
                                        <td>${money(i.unitPrice)}</td>
                                        <td>${money(i.lineTotal)}</td>
                                        <td>${badge(i.itemStatus)}</td>
                                    </tr>
                                `).join('')}
                            </tbody>
                        </table>
                    </div>
                </div>`;
            }).join('') : `<div class="card empty-state"><h3>No orders yet</h3><p>Orders you place will appear here with real-time tracking.</p><a class="btn btn-primary mt-2" href="#/products">Start Shopping</a></div>`}
        </div>
    </div>`;
}

function openEditShippingModal(orderId, name, phone, addr) {
    openModal(`
        <h3 class="card-title">Update Delivery Details</h3>
        <form onsubmit="submitEditShipping(event, ${orderId})">
            <div class="field mb-2"><label>Recipient Name</label><input name="shippingName" required value="${name}"></div>
            <div class="field mb-2"><label>Phone</label><input name="shippingPhone" required value="${phone}"></div>
            <div class="field mb-2"><label>Address</label><textarea name="shippingAddress" required>${addr}</textarea></div>
            <div class="row-actions">
                <button class="btn btn-primary" type="submit">Save Changes</button>
                <button class="btn btn-outline" type="button" onclick="closeModal()">Cancel</button>
            </div>
        </form>
    `);
}

async function submitEditShipping(e, orderId) {
    e.preventDefault();
    try {
        await api(`/orders/${orderId}/shipping`, { method: 'PUT', body: JSON.stringify(Object.fromEntries(new FormData(e.target))) });
        closeModal();
        toast('Delivery details updated.', 'success');
        await renderCustomerOrders();
    } catch (err) { toast(err.message, 'error'); }
}

async function cancelOrder(orderId) {
    if (!confirm('Cancel this order? Stock will be restored.')) return;
    try {
        await api(`/orders/${orderId}/cancel`, { method: 'POST' });
        toast('Order cancelled.', 'success');
        await renderCustomerOrders();
    } catch (err) { toast(err.message, 'error'); }
}

async function renderCustomerProfile() {
    if (!requireCustomerGuard()) return;
    showLoading();
    const addresses = await api('/addresses');

    appEl().innerHTML = `
    <div class="dash-layout">
        ${customerSidebar('profile')}
        <div class="dash-content">
            <div class="card">
                <h3 class="card-title">My Profile</h3>
                <form class="form-grid" onsubmit="updateMyProfile(event)">
                    <div class="field"><label>Full Name</label><input name="fullName" required value="${esc(state.user.fullName)}"></div>
                    <div class="field"><label>Email (read-only)</label><input value="${esc(state.user.email)}" disabled></div>
                    <div class="field"><label>Phone</label><input name="phone" value="${esc(state.user.phone || '')}"></div>
                    <div class="field"><label>Default Address</label><input name="defaultAddress" value="${esc(state.user.defaultAddress || '')}"></div>
                    <div class="span-2"><button class="btn btn-primary" type="submit">Save Profile</button></div>
                </form>
            </div>

            <div class="card">
                <div class="section-head" style="margin-bottom:14px;">
                    <h3 class="card-title" style="margin:0;">Saved Addresses (${addresses.length})</h3>
                    <button class="btn btn-primary btn-sm" onclick="openAddressModal()">+ Add Address</button>
                </div>
                ${addresses.length ? `
                <div class="form-grid">
                    ${addresses.map(a => `
                        <div class="card" style="padding:16px;background:var(--bg);">
                            <strong>${esc(a.recipientName)} ${a.isDefault ? '<span class="badge badge-confirmed">Default</span>' : ''}</strong>
                            <div class="muted" style="font-size:13px;margin:4px 0;">${esc(a.phone)}</div>
                            <div style="font-size:13.5px;">${esc(a.formatted)}</div>
                            <div class="row-actions mt-2">
                                <button class="btn btn-outline btn-sm" onclick='openAddressModal(${JSON.stringify(a).replace(/'/g,"&#39;")})'>Edit</button>
                                <button class="btn btn-danger btn-sm" onclick="deleteAddress(${a.id})">Delete</button>
                            </div>
                        </div>
                    `).join('')}
                </div>` : `<p class="muted">No saved addresses yet. Add one for faster checkout.</p>`}
            </div>
        </div>
    </div>`;
}

async function updateMyProfile(e) {
    e.preventDefault();
    try {
        state.user = await api('/auth/profile', { method: 'PUT', body: JSON.stringify(Object.fromEntries(new FormData(e.target))) });
        updateNavbar();
        toast('Profile updated!', 'success');
    } catch (err) { toast(err.message, 'error'); }
}

function openAddressModal(existing = null) {
    const a = existing || {};
    openModal(`
        <h3 class="card-title">${a.id ? 'Edit Address' : 'Add New Address'}</h3>
        <form class="form-grid" onsubmit="saveAddress(event, ${a.id || 'null'})">
            <div class="field"><label>Recipient Name</label><input name="recipientName" required value="${esc(a.recipientName || state.user.fullName)}"></div>
            <div class="field"><label>Phone</label><input name="phone" required value="${esc(a.phone || state.user.phone || '')}"></div>
            <div class="field span-2"><label>Address Line 1</label><input name="addressLine1" required value="${esc(a.addressLine1 || '')}"></div>
            <div class="field span-2"><label>Address Line 2 (Optional)</label><input name="addressLine2" value="${esc(a.addressLine2 || '')}"></div>
            <div class="field"><label>City</label><input name="city" required value="${esc(a.city || '')}"></div>
            <div class="field"><label>State</label><input name="state" required value="${esc(a.state || '')}"></div>
            <div class="field"><label>Pincode</label><input name="pincode" required value="${esc(a.pincode || '')}"></div>
            <div class="field" style="justify-content:end;"><label style="display:flex;gap:8px;align-items:center;"><input type="checkbox" name="isDefault" style="width:auto;" ${a.isDefault ? 'checked' : ''}> Set as default</label></div>
            <div class="span-2 row-actions">
                <button class="btn btn-primary" type="submit">Save Address</button>
                <button class="btn btn-outline" type="button" onclick="closeModal()">Cancel</button>
            </div>
        </form>
    `);
}

async function saveAddress(e, id) {
    e.preventDefault();
    const fd = new FormData(e.target);
    const body = Object.fromEntries(fd);
    body.isDefault = fd.get('isDefault') === 'on';
    try {
        await api(id ? `/addresses/${id}` : '/addresses', { method: id ? 'PUT' : 'POST', body: JSON.stringify(body) });
        closeModal();
        toast('Address saved!', 'success');
        await renderCustomerProfile();
    } catch (err) { toast(err.message, 'error'); }
}

async function deleteAddress(id) {
    if (!confirm('Delete this saved address?')) return;
    await api('/addresses/' + id, { method: 'DELETE' });
    toast('Address deleted.');
    await renderCustomerProfile();
}
