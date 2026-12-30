/* =====================================================================
   MivoraShop — Admin Command Center Views
   Dashboard, Customers, Sellers, Products, Orders, Financial Reports
   ===================================================================== */

function adminSidebar(active) {
    const items = [
        ['#/admin/dashboard', 'Dashboard', 'dash'],
        ['#/admin/customers', 'Customers', 'customers'],
        ['#/admin/sellers', 'Sellers', 'sellers'],
        ['#/admin/products', 'Products & Categories', 'products'],
        ['#/admin/orders', 'Orders', 'orders'],
        ['#/admin/reports', 'Financial Reports', 'reports']
    ];
    return `
    <aside class="dash-sidebar">
        <div class="side-head">
            <small>Admin Console</small>
            <strong>${esc(state.user?.fullName || 'Administrator')}</strong>
        </div>
        <nav class="side-nav">
            ${items.map(([href, label, key]) => `<a href="${href}" class="${active === key ? 'active' : ''}">${label}</a>`).join('')}
        </nav>
    </aside>`;
}

function requireAdminGuard() {
    if (!state.user || state.user.role !== 'ADMIN') {
        navigate('#/admin/login');
        return false;
    }
    return true;
}

async function renderAdminDashboard() {
    if (!requireAdminGuard()) return;
    showLoading();
    const d = await api('/admin/dashboard');
    const maxCatRev = Math.max(1, ...(d.categorySummary || []).map(c => Number(c.revenue || c.productCount || 1)));

    appEl().innerHTML = `
    <div class="dash-layout">
        ${adminSidebar('dash')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">OVERVIEW</p><h2>Admin Dashboard</h2><p>Live platform metrics calculated directly from MySQL via JDBC &amp; Hibernate.</p></div>
                <button class="btn btn-outline btn-sm" onclick="renderAdminDashboard()">↻ Refresh</button>
            </div>

            <div class="kpi-grid">
                <div class="kpi-card"><span>Total Customers</span><strong>${d.totalCustomers}</strong></div>
                <div class="kpi-card sky"><span>Total Sellers</span><strong>${d.totalSellers}</strong><small>${d.pendingSellers} pending approval</small></div>
                <div class="kpi-card teal"><span>Total Products</span><strong>${d.totalProducts}</strong><small>${d.activeProducts} active</small></div>
                <div class="kpi-card navy"><span>Total Orders</span><strong>${d.totalOrders}</strong><small>${d.completedOrders} completed · ${d.cancelledOrders} cancelled</small></div>
                <div class="kpi-card navy"><span>Total Sales</span><strong>${money(d.totalSales)}</strong></div>
                <div class="kpi-card teal"><span>Platform Revenue (5%)</span><strong>${money(d.platformRevenue)}</strong></div>
                <div class="kpi-card sky"><span>Seller Earnings Credited</span><strong>${money(d.sellerEarnings)}</strong></div>
                <div class="kpi-card"><span>Pending Payments</span><strong>${d.pendingPayments}</strong><small>Payable: ${money(d.pendingSellerPayable)}</small></div>
            </div>

            <div class="card">
                <h3 class="card-title">Category Performance</h3>
                ${(d.categorySummary || []).map(c => {
                    const val = Number(c.revenue) > 0 ? Number(c.revenue) : Number(c.productCount);
                    const pct = Math.min(100, Math.round((val / maxCatRev) * 100));
                    return `<div class="bar-row">
                        <strong>${esc(c.categoryName)}</strong>
                        <div class="bar-track"><div class="bar-fill" style="width:${pct}%"></div></div>
                        <span class="text-right">${Number(c.revenue) > 0 ? money(c.revenue) : `${c.productCount} items`}</span>
                    </div>`;
                }).join('')}
            </div>
        </div>
    </div>`;
}

async function renderAdminCustomers() {
    if (!requireAdminGuard()) return;
    showLoading();
    const list = await api('/admin/customers');

    appEl().innerHTML = `
    <div class="dash-layout">
        ${adminSidebar('customers')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">ACCOUNTS</p><h2>Customer Management (${list.length})</h2></div>
            </div>
            <div class="card">
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr><th>ID</th><th>Customer</th><th>Email</th><th>Phone</th><th>Orders</th><th>Status</th><th>Actions</th></tr></thead>
                        <tbody>
                            ${list.map(c => `
                                <tr>
                                    <td>#${c.id}</td>
                                    <td><strong>${esc(c.fullName)}</strong></td>
                                    <td>${esc(c.email)}</td>
                                    <td>${esc(c.phone || '—')}</td>
                                    <td>${c.totalOrders}</td>
                                    <td>${badge(c.status)}</td>
                                    <td>
                                        <div class="row-actions">
                                            <button class="btn btn-outline btn-sm" onclick='openAdminCustomerModal(${JSON.stringify(c).replace(/'/g,"&#39;")})'>Edit</button>
                                            <button class="btn ${c.status === 'ACTIVE' ? 'btn-danger' : 'btn-teal'} btn-sm" onclick="toggleAdminCustomerStatus(${c.id}, '${c.status === 'ACTIVE' ? 'DEACTIVATED' : 'ACTIVE'}')">
                                                ${c.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                                            </button>
                                        </div>
                                    </td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>`;
}

function openAdminCustomerModal(c) {
    openModal(`
        <h3 class="card-title">Edit Customer #${c.id}</h3>
        <form onsubmit="submitAdminCustomer(event, ${c.id})">
            <div class="field mb-2"><label>Full Name</label><input name="fullName" required value="${esc(c.fullName)}"></div>
            <div class="field mb-2"><label>Phone</label><input name="phone" value="${esc(c.phone || '')}"></div>
            <div class="field mb-2"><label>Default Address</label><input name="defaultAddress" value="${esc(c.defaultAddress || '')}"></div>
            <div class="field mb-2"><label>Status</label><select name="status"><option value="ACTIVE" ${c.status === 'ACTIVE' ? 'selected' : ''}>ACTIVE</option><option value="DEACTIVATED" ${c.status === 'DEACTIVATED' ? 'selected' : ''}>DEACTIVATED</option></select></div>
            <div class="row-actions"><button class="btn btn-primary" type="submit">Save</button><button class="btn btn-outline" type="button" onclick="closeModal()">Cancel</button></div>
        </form>
    `);
}

async function submitAdminCustomer(e, id) {
    e.preventDefault();
    try {
        await api('/admin/customers/' + id, { method: 'PUT', body: JSON.stringify(Object.fromEntries(new FormData(e.target))) });
        closeModal();
        toast('Customer updated!', 'success');
        await renderAdminCustomers();
    } catch (err) { toast(err.message, 'error'); }
}

async function toggleAdminCustomerStatus(id, status) {
    if (!confirm(`Set this customer status to ${status}?`)) return;
    await api(`/admin/customers/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) });
    toast('Customer status updated.', 'success');
    await renderAdminCustomers();
}

async function renderAdminSellers() {
    if (!requireAdminGuard()) return;
    showLoading();
    const list = await api('/admin/sellers');

    appEl().innerHTML = `
    <div class="dash-layout">
        ${adminSidebar('sellers')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">MERCHANTS</p><h2>Seller Management (${list.length})</h2></div>
            </div>
            <div class="card">
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr><th>Shop</th><th>Owner</th><th>Doc</th><th>Products</th><th>Sales</th><th>Credited</th><th>Status</th><th>Actions</th></tr></thead>
                        <tbody>
                            ${list.map(s => `
                                <tr>
                                    <td><strong>${esc(s.shopName)}</strong><div class="muted" style="font-size:11.5px;">${esc(s.shopAddress)}</div></td>
                                    <td>${esc(s.ownerName)}<div class="muted" style="font-size:11.5px;">${esc(s.email)}</div></td>
                                    <td>${s.businessDocument ? `<a class="link-btn" href="${esc(s.businessDocument)}" target="_blank">View Doc</a>` : '<span class="muted">—</span>'}</td>
                                    <td>${s.productCount}</td>
                                    <td>${money(s.totalSales)}</td>
                                    <td><strong style="color:var(--turkish);">${money(s.creditedEarnings)}</strong></td>
                                    <td>${badge(s.approvalStatus)}</td>
                                    <td>
                                        <div class="row-actions">
                                            ${s.approvalStatus !== 'APPROVED' ? `<button class="btn btn-teal btn-sm" onclick="adminSellerAction(${s.id}, 'approve')">Approve</button>` : ''}
                                            ${s.approvalStatus !== 'REJECTED' ? `<button class="btn btn-danger btn-sm" onclick="adminSellerAction(${s.id}, 'reject')">Reject</button>` : ''}
                                            <button class="btn btn-outline btn-sm" onclick="viewSellerProductsModal(${s.id}, '${esc(s.shopName)}')">Products</button>
                                        </div>
                                    </td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>`;
}

async function adminSellerAction(id, action) {
    await api(`/admin/sellers/${id}/${action}`, { method: 'POST' });
    toast(`Seller ${action}d!`, 'success');
    await renderAdminSellers();
}

async function viewSellerProductsModal(sellerId, shopName) {
    const prods = await api(`/admin/sellers/${sellerId}/products`);
    openModal(`
        <h3 class="card-title">${esc(shopName)} — Products (${prods.length})</h3>
        ${prods.length ? `<div class="table-wrap"><table class="data-table"><thead><tr><th>Product</th><th>Price</th><th>Stock</th><th>Status</th></tr></thead><tbody>
            ${prods.map(p => `<tr><td>${esc(p.name)}</td><td>${money(p.price)}</td><td>${p.stock}</td><td>${badge(p.status)}</td></tr>`).join('')}
        </tbody></table></div>` : `<p class="muted">No products listed by this seller.</p>`}
        <div class="mt-2 text-right"><button class="btn btn-outline" onclick="closeModal()">Close</button></div>
    `);
}

async function renderAdminProducts() {
    if (!requireAdminGuard()) return;
    showLoading();
    const [products, cats] = await Promise.all([api('/admin/products'), api('/admin/categories')]);

    appEl().innerHTML = `
    <div class="dash-layout">
        ${adminSidebar('products')}
        <div class="dash-content">
            <div class="card">
                <h3 class="card-title">Add Category</h3>
                <form class="form-grid" onsubmit="adminAddCategory(event)">
                    <div class="field"><label>Category Name</label><input name="name" required placeholder="e.g. Festive Decor"></div>
                    <div class="field"><label>Collection Group</label>
                        <select name="parentCategory">
                            <option>Women's Fashion</option><option>Men's Fashion</option><option>Footwear</option>
                            <option>Watches</option><option>Jewellery and Accessories</option><option>Home and Crafts</option>
                            <option>Devotional Collection</option><option>Kitchen &amp; Living</option>
                        </select>
                    </div>
                    <div class="field span-2"><label>Description</label><input name="description" placeholder="Short description"></div>
                    <div class="span-2"><button class="btn btn-primary btn-sm" type="submit">+ Add Category</button></div>
                </form>
                <div class="meta-pills mt-2">${cats.map(c => `<span class="meta-pill">${esc(c.name)}</span>`).join('')}</div>
            </div>

            <div class="card">
                <div class="section-head" style="margin-bottom:12px;">
                    <h3 class="card-title" style="margin:0;">All Marketplace Products (${products.length})</h3>
                </div>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr><th>Img</th><th>Product</th><th>Category</th><th>Seller</th><th>Price</th><th>Stock</th><th>Status</th><th>Action</th></tr></thead>
                        <tbody>
                            ${products.map(p => `
                                <tr>
                                    <td><img class="thumb-sm" src="${esc(p.imageUrl || '/images/products/default-product.svg')}"></td>
                                    <td><strong>${esc(p.name)}</strong></td>
                                    <td>${esc(p.categoryName)}</td>
                                    <td>${esc(p.shopName)}</td>
                                    <td><strong>${money(p.price)}</strong></td>
                                    <td>${p.stock}</td>
                                    <td>${badge(p.status)}</td>
                                    <td><button class="btn btn-danger btn-sm" onclick="adminDeleteProduct(${p.id})">Remove</button></td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>`;
}

async function adminAddCategory(e) {
    e.preventDefault();
    try {
        await api('/admin/categories', { method: 'POST', body: JSON.stringify(Object.fromEntries(new FormData(e.target))) });
        state.categories = [];
        toast('Category created!', 'success');
        await renderAdminProducts();
    } catch (err) { toast(err.message, 'error'); }
}

async function adminDeleteProduct(id) {
    if (!confirm('Remove this product from the marketplace?')) return;
    await api('/admin/products/' + id, { method: 'DELETE' });
    toast('Product removed.', 'success');
    await renderAdminProducts();
}

async function renderAdminOrders() {
    if (!requireAdminGuard()) return;
    showLoading();
    const list = await api('/admin/orders');

    appEl().innerHTML = `
    <div class="dash-layout">
        ${adminSidebar('orders')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">OPERATIONS</p><h2>All Orders (${list.length})</h2></div>
            </div>
            <div class="card">
                ${list.length ? `
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr><th>Order ID</th><th>Customer</th><th>Items</th><th>Total</th><th>Payment</th><th>Status</th><th>Actions</th></tr></thead>
                        <tbody>
                            ${list.map(o => `
                                <tr>
                                    <td><strong>${esc(o.orderNumber)}</strong><div class="muted" style="font-size:11px;">${formatDate(o.createdAt)}</div></td>
                                    <td>${esc(o.customerName)}<div class="muted" style="font-size:11.5px;">${esc(o.customerEmail)}</div></td>
                                    <td>${o.items.length} item(s)</td>
                                    <td><strong>${money(o.totalAmount)}</strong></td>
                                    <td>${badge(o.paymentStatus)}<div class="muted" style="font-size:11px;">${esc(o.paymentMethod)}</div></td>
                                    <td>${badge(o.orderStatus)}</td>
                                    <td>
                                        <div class="row-actions">
                                            ${o.paymentMethod === 'COD' && o.paymentStatus !== 'PAID' && o.orderStatus !== 'CANCELLED'
                                                ? `<button class="btn btn-teal btn-sm" onclick="adminMarkCodPaid(${o.id})">Mark COD Paid</button>` : ''}
                                            ${!['CANCELLED','COMPLETED'].includes(o.orderStatus)
                                                ? `<button class="btn btn-danger btn-sm" onclick="adminCancelOrder(${o.id})">Cancel</button>` : ''}
                                        </div>
                                    </td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>` : `<p class="muted">No orders placed yet.</p>`}
            </div>
        </div>
    </div>`;
}

async function adminMarkCodPaid(id) {
    if (!confirm('Mark COD payment as collected & credit sellers?')) return;
    await api(`/admin/orders/${id}/mark-cod-paid`, { method: 'POST' });
    toast('COD marked paid & sellers credited!', 'success');
    await renderAdminOrders();
}

async function adminCancelOrder(id) {
    if (!confirm('Cancel this order and restore stock?')) return;
    await api(`/admin/orders/${id}/cancel`, { method: 'POST', body: JSON.stringify({ status: 'CANCELLED', note: 'Cancelled by admin' }) });
    toast('Order cancelled.', 'success');
    await renderAdminOrders();
}

async function renderAdminReports() {
    if (!requireAdminGuard()) return;
    showLoading();
    const r = await api('/admin/reports/financial');

    appEl().innerHTML = `
    <div class="dash-layout">
        ${adminSidebar('reports')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">FINANCE ANALYTICS (JDBC)</p><h2>Financial Reports</h2><p>Platform commission (5%), collections, and seller payables.</p></div>
            </div>
            <div class="kpi-grid">
                <div class="kpi-card navy"><span>Gross Order Value</span><strong>${money(r.grossOrderValue)}</strong></div>
                <div class="kpi-card teal"><span>Successful Payments</span><strong>${money(r.successfulPaymentsAmount)}</strong><small>${r.successfulPaymentsCount} paid · ${r.failedPaymentsCount} failed</small></div>
                <div class="kpi-card sky"><span>COD Collections</span><strong>${money(r.codCollected)}</strong></div>
                <div class="kpi-card"><span>Simulated Online Collected</span><strong>${money(r.simulatedOnlineCollected)}</strong></div>
                <div class="kpi-card teal"><span>Platform Commission (5%)</span><strong>${money(r.platformRevenue || r.platformCommission)}</strong></div>
                <div class="kpi-card navy"><span>Seller Earnings Credited</span><strong>${money(r.sellerCreditedTotal)}</strong></div>
                <div class="kpi-card sky"><span>Seller Payable (Pending)</span><strong>${money(r.sellerPayablePending)}</strong></div>
                <div class="kpi-card"><span>Pending Payments</span><strong>${money(r.pendingPaymentsAmount)}</strong><small>${r.pendingPaymentsCount} awaiting</small></div>
            </div>

            <div class="card">
                <h3 class="card-title">Seller-Wise Revenue &amp; Commission</h3>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr><th>Shop</th><th>Owner</th><th>Orders</th><th>Units Sold</th><th>Gross Sales</th><th>Commission (5%)</th><th>Credited</th><th>Pending</th></tr></thead>
                        <tbody>
                            ${(r.sellerBreakdown || []).map(s => `
                                <tr>
                                    <td><strong>${esc(s.shopName)}</strong></td>
                                    <td>${esc(s.ownerName)}</td>
                                    <td>${s.totalOrders}</td>
                                    <td>${s.unitsSold}</td>
                                    <td>${money(s.totalSales)}</td>
                                    <td>${money(s.commissionEarned)}</td>
                                    <td><strong style="color:var(--turkish);">${money(s.creditedEarnings)}</strong></td>
                                    <td>${money(s.pendingEarnings)}</td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>
            </div>

            <div class="card">
                <h3 class="card-title">Recent Seller Credit Transactions</h3>
                ${(r.recentTransactions || []).length ? `
                <div class="table-wrap"><table class="data-table">
                    <thead><tr><th>Ref</th><th>Order</th><th>Product</th><th>Gross</th><th>Commission</th><th>Seller Net</th><th>Date</th></tr></thead>
                    <tbody>
                        ${r.recentTransactions.map(t => `
                            <tr>
                                <td><code>${esc(t.transactionReference)}</code></td>
                                <td><strong>${esc(t.orderNumber)}</strong></td>
                                <td>${esc(t.productName)} × ${t.quantity}</td>
                                <td>${money(t.grossAmount)}</td>
                                <td>${money(t.commissionAmount)}</td>
                                <td><strong style="color:var(--turkish);">${money(t.netEarning)}</strong></td>
                                <td>${formatDate(t.createdAt)}</td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table></div>` : `<p class="muted">No credited transactions recorded yet.</p>`}
            </div>
        </div>
    </div>`;
}
