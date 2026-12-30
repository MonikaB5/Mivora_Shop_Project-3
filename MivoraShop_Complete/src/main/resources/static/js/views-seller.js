/* =====================================================================
   MivoraShop — Seller Studio Views (Approved Sellers Only)
   Dashboard, Searchable Product Management, Multi-Image Editor,
   Sizes/Colors/Discounted Price, Orders, Earnings, Transactions
   ===================================================================== */

let sellerDraftImages = [];

function sellerSidebar(active) {
    const items = [
        ['#/seller/dashboard', 'Dashboard', 'dash'],
        ['#/seller/products', 'Manage Products', 'products'],
        ['#/seller/products/add', 'Add Product', 'add'],
        ['#/seller/orders', 'Seller Orders', 'orders'],
        ['#/seller/earnings', 'Earnings', 'earnings'],
        ['#/seller/transactions', 'Transactions', 'tx']
    ];
    return `
    <aside class="dash-sidebar">
        <div class="side-head">
            <small>Seller Studio</small>
            <strong>${esc(state.user?.shopName || state.user?.fullName || '')}</strong>
        </div>
        <nav class="side-nav">
            ${items.map(([href, label, key]) => `<a href="${href}" class="${active === key ? 'active' : ''}">${label}</a>`).join('')}
        </nav>
    </aside>`;
}

function requireApprovedSellerUI() {
    if (!state.user || state.user.role !== 'SELLER') {
        navigate('#/login/seller');
        return false;
    }
    if (state.user.approvalStatus && state.user.approvalStatus !== 'APPROVED') {
        toast('Only approved sellers can access the Seller Dashboard.', 'error');
        navigate('#/login/seller');
        return false;
    }
    return true;
}

async function renderSellerDashboard() {
    if (!requireApprovedSellerUI()) return;
    showLoading();
    const d = await api('/seller/dashboard');
    appEl().innerHTML = `
    <div class="dash-layout">
        ${sellerSidebar('dash')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div>
                    <p class="eyebrow eyebrow-dark">SELLER STUDIO</p>
                    <h2>${esc(d.shop?.shopName || 'Seller Dashboard')}</h2>
                    <p>Owner: ${esc(d.shop?.ownerName)} · ${badge(d.shop?.approvalStatus)}</p>
                </div>
                <a class="btn btn-primary" href="#/seller/products/add">+ Add Product</a>
            </div>

            <div class="kpi-grid">
                <div class="kpi-card"><span>Total Products</span><strong>${d.totalProducts}</strong><small>${d.activeProducts} active</small></div>
                <div class="kpi-card sky"><span>Total Orders</span><strong>${d.totalOrders}</strong><small>${d.pendingOrders} pending</small></div>
                <div class="kpi-card teal"><span>Completed Orders</span><strong>${d.completedOrders}</strong><small>${d.lowStock} low stock</small></div>
                <div class="kpi-card navy"><span>Total Sales</span><strong>${money(d.totalSales)}</strong></div>
                <div class="kpi-card teal"><span>Credited Earnings</span><strong>${money(d.creditedEarnings)}</strong><small>After 5% commission</small></div>
                <div class="kpi-card sky"><span>Pending Earnings</span><strong>${money(d.pendingEarnings)}</strong><small>Awaiting payment</small></div>
                <div class="kpi-card"><span>Platform Commission</span><strong>${money(d.totalCommission)}</strong></div>
                <div class="kpi-card navy"><span>Out of Stock</span><strong>${d.outOfStock}</strong></div>
            </div>

            <div class="card">
                <h3 class="card-title">Shop Profile</h3>
                <div class="form-grid">
                    <div><small class="muted">Email</small><div><strong>${esc(d.shop?.email)}</strong></div></div>
                    <div><small class="muted">Phone</small><div><strong>${esc(d.shop?.phone)}</strong></div></div>
                    <div class="span-2"><small class="muted">Business Address</small><div>${esc(d.shop?.shopAddress)}</div></div>
                </div>
            </div>
        </div>
    </div>`;
}

async function renderSellerProducts(filter = {}) {
    if (!requireApprovedSellerUI()) return;
    showLoading();
    if (!state.categories.length) state.categories = await api('/categories');
    const qs = new URLSearchParams();
    if (filter.q) qs.set('q', filter.q);
    if (filter.categoryId) qs.set('categoryId', filter.categoryId);
    if (filter.availability) qs.set('availability', filter.availability);
    const list = await api('/seller/products' + (qs.toString() ? '?' + qs.toString() : ''));

    appEl().innerHTML = `
    <div class="dash-layout">
        ${sellerSidebar('products')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">INVENTORY</p><h2>Manage Products (${list.length})</h2></div>
                <a class="btn btn-primary" href="#/seller/products/add">+ Add New Product</a>
            </div>

            <div class="card">
                <form class="filter-bar" style="grid-template-columns:1.4fr 1fr 0.9fr auto;margin-bottom:0;" onsubmit="filterSellerProducts(event)">
                    <div class="field"><label>Search</label><input type="search" name="q" value="${esc(filter.q || '')}" placeholder="Name, SKU or brand…"></div>
                    <div class="field"><label>Category</label>
                        <select name="categoryId">
                            <option value="">All Categories</option>
                            ${state.categories.map(c => `<option value="${c.id}" ${String(filter.categoryId || '') === String(c.id) ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}
                        </select>
                    </div>
                    <div class="field"><label>Availability</label>
                        <select name="availability">
                            <option value="">All</option>
                            <option value="IN_STOCK" ${filter.availability === 'IN_STOCK' ? 'selected' : ''}>In Stock</option>
                            <option value="LOW_STOCK" ${filter.availability === 'LOW_STOCK' ? 'selected' : ''}>Low Stock</option>
                            <option value="OUT_OF_STOCK" ${filter.availability === 'OUT_OF_STOCK' ? 'selected' : ''}>Out of Stock</option>
                            <option value="INACTIVE" ${filter.availability === 'INACTIVE' ? 'selected' : ''}>Inactive</option>
                        </select>
                    </div>
                    <div style="display:flex;gap:8px;">
                        <button class="btn btn-primary" type="submit">Filter</button>
                        <button class="btn btn-outline" type="button" onclick="renderSellerProducts({})">Reset</button>
                    </div>
                </form>
            </div>

            <div class="card">
                ${list.length ? `
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr><th>Img</th><th>Product</th><th>Category</th><th>Price</th><th>Stock</th><th>Variants</th><th>Status</th><th>Actions</th></tr></thead>
                        <tbody>
                            ${list.map(p => `
                                <tr>
                                    <td><img class="thumb-sm" src="${esc(p.imageUrl || '/images/products/default-product.svg')}"></td>
                                    <td><strong>${esc(p.name)}</strong><div class="muted" style="font-size:11.5px;">SKU: ${esc(p.sku || '—')} · ${(p.images || []).length} img</div></td>
                                    <td>${esc(p.categoryName)}</td>
                                    <td>
                                        <strong>${money(p.effectivePrice ?? p.price)}</strong>
                                        ${p.discountedPrice ? `<div class="muted" style="font-size:11px;text-decoration:line-through;">${money(p.price)}</div>` : ''}
                                    </td>
                                    <td>${p.stock === 0 ? `<span class="badge badge-failed">Out of Stock</span>` : (p.stock <= p.lowStockThreshold ? `<span class="badge badge-pending">Low (${p.stock})</span>` : `<span class="badge badge-active">${p.stock}</span>`)}</td>
                                    <td style="font-size:11.5px;" class="muted">${p.sizes ? 'S: ' + esc(p.sizes) : ''}${p.sizes && p.colors ? '<br>' : ''}${p.colors ? 'C: ' + esc(p.colors) : ''}${!p.sizes && !p.colors ? '—' : ''}</td>
                                    <td>${badge(p.status)}</td>
                                    <td>
                                        <div class="row-actions">
                                            <a class="btn btn-outline btn-sm" href="#/seller/products/edit/${p.id}">Edit</a>
                                            <button class="btn btn-danger btn-sm" onclick="deleteSellerProduct(${p.id})">Delete</button>
                                        </div>
                                    </td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>` : `<p class="muted">No products match your filter.</p>`}
            </div>
        </div>
    </div>`;
}

function filterSellerProducts(e) {
    e.preventDefault();
    const fd = Object.fromEntries(new FormData(e.target));
    renderSellerProducts(fd);
}

async function deleteSellerProduct(id) {
    if (!confirm('Are you sure you want to delete this product? Products linked to orders will be safely archived.')) return;
    try {
        await api('/seller/products/' + id, { method: 'DELETE' });
        toast('Product deleted.', 'success');
        await renderSellerProducts({});
    } catch (err) { toast(err.message, 'error'); }
}

async function renderSellerProductForm(productId = null) {
    if (!requireApprovedSellerUI()) return;
    showLoading();
    if (!state.categories.length) state.categories = await api('/categories');
    const p = productId ? await api('/seller/products/' + productId) : {};
    sellerDraftImages = (p.images && p.images.length) ? [...p.images] : (p.imageUrl ? [p.imageUrl] : []);

    // Group categories by parentCategory
    const grouped = {};
    state.categories.forEach(c => {
        const g = c.parentCategory || 'Other';
        if (!grouped[g]) grouped[g] = [];
        grouped[g].push(c);
    });

    appEl().innerHTML = `
    <div class="dash-layout">
        ${sellerSidebar(productId ? 'products' : 'add')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">CATALOG EDITOR</p><h2>${productId ? 'Edit Product' : 'Add New Product'}</h2></div>
                <a class="btn btn-outline" href="#/seller/products">← Back</a>
            </div>
            <div class="card">
                <div id="prodErr"></div>
                <form class="form-grid" onsubmit="saveSellerProduct(event, ${productId || 'null'})">
                    <div class="field span-2"><label>Product Name</label><input name="name" required value="${esc(p.name || '')}" placeholder="e.g. Royal Blue Kanchipuram Saree"></div>
                    <div class="field">
                        <label>Category</label>
                        <select name="categoryId" required>
                            <option value="">Select Category</option>
                            ${Object.entries(grouped).map(([grp, list]) => `
                                <optgroup label="${esc(grp)}">
                                    ${list.map(c => `<option value="${c.id}" ${Number(c.id) === Number(p.categoryId) ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}
                                </optgroup>
                            `).join('')}
                        </select>
                    </div>
                    <div class="field"><label>Brand</label><input name="brand" value="${esc(p.brand || '')}" placeholder="Brand name"></div>
                    <div class="field"><label>Regular Price (₹)</label><input type="number" step="0.01" min="1" name="price" required value="${esc(p.price ?? '')}"></div>
                    <div class="field"><label>Discounted Selling Price (₹, optional)</label><input type="number" step="0.01" min="1" name="discountedPrice" value="${esc(p.discountedPrice ?? '')}" placeholder="Must be less than Regular Price"></div>
                    <div class="field"><label>MRP / Original Price (₹, optional)</label><input type="number" step="0.01" min="0" name="originalPrice" value="${esc(p.originalPrice ?? '')}"></div>
                    <div class="field"><label>Stock Quantity</label><input type="number" min="0" name="stock" required value="${esc(p.stock ?? 10)}"></div>
                    <div class="field"><label>Low Stock Alert Threshold</label><input type="number" min="0" name="lowStockThreshold" value="${esc(p.lowStockThreshold ?? 5)}"></div>
                    <div class="field"><label>SKU (Optional)</label><input name="sku" value="${esc(p.sku || '')}" placeholder="Auto-generated if blank"></div>
                    <div class="field"><label>Available Sizes (comma-separated)</label><input name="sizes" value="${esc(p.sizes || '')}" placeholder="S, M, L, XL  or  UK 6, 7, 8"></div>
                    <div class="field"><label>Available Colours (comma-separated)</label><input name="colors" value="${esc(p.colors || '')}" placeholder="Royal Blue, Navy, Sky Blue"></div>
                    <div class="field">
                        <label>Status</label>
                        <select name="status">
                            <option value="ACTIVE" ${p.status !== 'INACTIVE' ? 'selected' : ''}>ACTIVE</option>
                            <option value="INACTIVE" ${p.status === 'INACTIVE' ? 'selected' : ''}>INACTIVE</option>
                        </select>
                    </div>
                    <div class="field span-2">
                        <label>Product Images (Upload multiple JPG/PNG/WEBP/GIF files, max 5 MB each)</label>
                        <div style="display:flex;gap:12px;align-items:center;flex-wrap:wrap;">
                            <input type="file" id="multiImgInput" accept="image/*" multiple style="max-width:300px;" onchange="uploadMultipleSellerImages(event)">
                            <input type="url" id="addImgUrlBox" placeholder="Or paste image URL & click Add" style="flex:1;min-width:220px;">
                            <button class="btn btn-outline btn-sm" type="button" onclick="addImageUrlChip()">+ Add URL</button>
                        </div>
                        <div id="sellerImgChips" class="img-chip-grid"></div>
                    </div>
                    <div class="field span-2"><label>Description</label><textarea name="description" required placeholder="Describe material, dimensions, care instructions and key highlights…">${esc(p.description || '')}</textarea></div>
                    <div class="span-2 row-actions">
                        <button class="btn btn-primary" type="submit">${productId ? 'Update Product' : 'Publish Product'}</button>
                        <a class="btn btn-outline" href="#/seller/products">Cancel</a>
                    </div>
                </form>
            </div>
        </div>
    </div>`;
    renderSellerImgChips();
}

function renderSellerImgChips() {
    const box = document.getElementById('sellerImgChips');
    if (!box) return;
    box.innerHTML = sellerDraftImages.length
        ? sellerDraftImages.map((url, idx) => `
            <div class="img-chip" title="${idx === 0 ? 'Primary Image' : 'Gallery Image'}">
                <img src="${esc(url)}" alt="Product">
                <button type="button" onclick="removeSellerImgChip(${idx})" title="Remove">×</button>
            </div>`).join('')
        : `<small class="muted">No images attached yet — upload one or more images above.</small>`;
}

function removeSellerImgChip(idx) {
    sellerDraftImages.splice(idx, 1);
    renderSellerImgChips();
}

function addImageUrlChip() {
    const input = document.getElementById('addImgUrlBox');
    const url = (input.value || '').trim();
    if (!url) return;
    sellerDraftImages.push(url);
    input.value = '';
    renderSellerImgChips();
}

async function uploadMultipleSellerImages(e) {
    const files = e.target.files;
    if (!files || !files.length) return;
    const fd = new FormData();
    for (const f of files) fd.append('files', f);
    try {
        const res = await api('/seller/products/upload-images', { method: 'POST', body: fd });
        (res.imageUrls || []).forEach(u => sellerDraftImages.push(u));
        renderSellerImgChips();
        toast(res.message || 'Images uploaded!', 'success');
    } catch (err) {
        toast(err.message, 'error');
    }
    e.target.value = '';
}

async function saveSellerProduct(e, id) {
    e.preventDefault();
    const errEl = document.getElementById('prodErr');
    errEl.innerHTML = '';
    const body = Object.fromEntries(new FormData(e.target));
    body.categoryId = Number(body.categoryId);
    body.price = Number(body.price);
    body.discountedPrice = body.discountedPrice ? Number(body.discountedPrice) : null;
    body.originalPrice = body.originalPrice ? Number(body.originalPrice) : null;
    body.stock = Number(body.stock);
    body.lowStockThreshold = body.lowStockThreshold ? Number(body.lowStockThreshold) : 5;

    if (body.price <= 0) {
        errEl.innerHTML = `<div class="form-error">Price must be greater than ₹0.</div>`;
        return;
    }
    if (body.stock < 0) {
        errEl.innerHTML = `<div class="form-error">Stock cannot be negative.</div>`;
        return;
    }
    if (body.discountedPrice !== null && body.discountedPrice >= body.price) {
        errEl.innerHTML = `<div class="form-error">Discounted price must be lower than the regular price.</div>`;
        return;
    }

    body.images = [...sellerDraftImages];
    body.imageUrl = sellerDraftImages[0] || '/images/products/default-product.svg';

    try {
        await api(id ? '/seller/products/' + id : '/seller/products', {
            method: id ? 'PUT' : 'POST',
            body: JSON.stringify(body)
        });
        toast(id ? 'Product updated successfully!' : 'Product published successfully!', 'success');
        navigate('#/seller/products');
    } catch (err) {
        errEl.innerHTML = `<div class="form-error">${esc(err.message)}</div>`;
    }
}

async function renderSellerOrders() {
    if (!requireApprovedSellerUI()) return;
    showLoading();
    const items = await api('/seller/orders');

    appEl().innerHTML = `
    <div class="dash-layout">
        ${sellerSidebar('orders')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">FULFILLMENT</p><h2>Incoming Customer Orders (${items.length})</h2></div>
            </div>
            <div class="card">
                ${items.length ? `
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr><th>Order</th><th>Customer</th><th>Product</th><th>Qty / Total</th><th>Your Earning</th><th>Payment</th><th>Status</th><th>Update</th></tr></thead>
                        <tbody>
                            ${items.map(i => `
                                <tr>
                                    <td><strong>${esc(i.orderNumber)}</strong><div class="muted" style="font-size:11px;">${formatDate(i.orderedAt)}</div></td>
                                    <td><strong>${esc(i.customerName)}</strong><div class="muted" style="font-size:11.5px;">${esc(i.shippingPhone)}</div><div class="muted" style="font-size:11px;max-width:170px;">${esc(i.shippingAddress)}</div></td>
                                    <td>${esc(i.productName)}</td>
                                    <td>${i.quantity} × ${money(i.unitPrice)}<div><strong>${money(i.lineTotal)}</strong></div></td>
                                    <td><strong style="color:var(--turkish);">${money(i.sellerEarning)}</strong><div class="muted" style="font-size:11px;">5% fee: ${money(i.commissionAmount)}</div>${i.sellerCredited ? '<span class="badge badge-credited">Credited</span>' : '<span class="badge badge-pending">Pending</span>'}</td>
                                    <td>${badge(i.orderPaymentStatus)}<div class="muted" style="font-size:11px;">${esc(i.orderPaymentMethod)}</div></td>
                                    <td>${badge(i.itemStatus)}</td>
                                    <td>
                                        ${i.itemStatus !== 'CANCELLED' ? `
                                        <div style="display:flex;flex-direction:column;gap:6px;">
                                            <select onchange="updateSellerOrderStatus(${i.id}, this.value)" style="padding:5px 8px;font-size:12px;">
                                                ${['CONFIRMED','PROCESSING','SHIPPED','DELIVERED','COMPLETED'].map(st => `<option value="${st}" ${i.itemStatus === st ? 'selected' : ''}>${st}</option>`).join('')}
                                            </select>
                                            ${i.orderPaymentMethod === 'COD' && i.orderPaymentStatus !== 'PAID'
                                                ? `<button class="btn btn-teal btn-sm" onclick="collectCod(${i.id})">Mark COD Collected</button>` : ''}
                                        </div>` : '<span class="muted">Cancelled</span>'}
                                    </td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>` : `<p class="muted">No customer orders yet.</p>`}
            </div>
        </div>
    </div>`;
}

async function updateSellerOrderStatus(itemId, status) {
    try {
        await api(`/seller/orders/${itemId}/status`, { method: 'PUT', body: JSON.stringify({ status }) });
        toast(`Order item updated to ${status}.`, 'success');
        await renderSellerOrders();
    } catch (err) { toast(err.message, 'error'); }
}

async function collectCod(itemId) {
    if (!confirm('Confirm that COD payment has been collected? Your net earning (after 5% commission) will be credited immediately.')) return;
    try {
        await api(`/seller/orders/${itemId}/collect-cod`, { method: 'POST' });
        toast('COD collected & earnings credited!', 'success');
        await renderSellerOrders();
    } catch (err) { toast(err.message, 'error'); }
}

async function renderSellerEarnings() {
    if (!requireApprovedSellerUI()) return;
    showLoading();
    const e = await api('/seller/earnings');

    appEl().innerHTML = `
    <div class="dash-layout">
        ${sellerSidebar('earnings')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">FINANCIAL LEDGER</p><h2>Seller Earnings</h2><p>Platform charges a flat 5% commission on every completed/paid order item.</p></div>
            </div>
            <div class="kpi-grid">
                <div class="kpi-card navy"><span>Total Sales</span><strong>${money(e.totalSales)}</strong></div>
                <div class="kpi-card teal"><span>Credited Earnings</span><strong>${money(e.creditedEarnings)}</strong></div>
                <div class="kpi-card sky"><span>Pending Earnings</span><strong>${money(e.pendingEarnings)}</strong></div>
                <div class="kpi-card"><span>Commission Paid (5%)</span><strong>${money(e.totalCommission)}</strong></div>
            </div>
            <div class="card">
                <h3 class="card-title">Pending Settlement Orders (${e.pendingItems.length})</h3>
                ${e.pendingItems.length ? `
                <div class="table-wrap"><table class="data-table">
                    <thead><tr><th>Order</th><th>Product</th><th>Order Amount</th><th>Commission (5%)</th><th>Expected Earning</th><th>Payment Status</th></tr></thead>
                    <tbody>
                        ${e.pendingItems.map(i => `
                            <tr>
                                <td><strong>${esc(i.orderNumber)}</strong></td>
                                <td>${esc(i.productName)} × ${i.quantity}</td>
                                <td>${money(i.lineTotal)}</td>
                                <td>${money(i.commissionAmount)}</td>
                                <td><strong style="color:var(--royal);">${money(i.sellerEarning)}</strong></td>
                                <td>${badge(i.orderPaymentStatus)} <small class="muted">${esc(i.orderPaymentMethod)}</small></td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table></div>` : `<p class="muted">No pending settlements.</p>`}
            </div>
        </div>
    </div>`;
}

async function renderSellerTransactions() {
    if (!requireApprovedSellerUI()) return;
    showLoading();
    const list = await api('/seller/transactions');

    appEl().innerHTML = `
    <div class="dash-layout">
        ${sellerSidebar('tx')}
        <div class="dash-content">
            <div class="section-head" style="margin-bottom:0;">
                <div><p class="eyebrow eyebrow-dark">LEDGER</p><h2>Transaction History (${list.length})</h2></div>
            </div>
            <div class="card">
                ${list.length ? `
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr><th>Reference</th><th>Order</th><th>Product</th><th>Gross</th><th>Commission (5%)</th><th>Net Credited</th><th>Status</th><th>Date</th></tr></thead>
                        <tbody>
                            ${list.map(t => `
                                <tr>
                                    <td><code>${esc(t.transactionReference)}</code></td>
                                    <td><strong>${esc(t.orderNumber)}</strong></td>
                                    <td>${esc(t.productName)} × ${t.quantity}</td>
                                    <td>${money(t.grossAmount)}</td>
                                    <td>${money(t.commissionAmount)}</td>
                                    <td><strong style="color:var(--turkish);">${money(t.netEarning)}</strong></td>
                                    <td>${badge(t.status)}</td>
                                    <td>${formatDate(t.createdAt)}</td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>` : `<p class="muted">No credited transactions yet.</p>`}
            </div>
        </div>
    </div>`;
}
