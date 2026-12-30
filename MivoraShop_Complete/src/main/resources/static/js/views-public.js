/* =====================================================================
   MivoraShop — Public Views
   Home (8 Collections), Catalog Filtering, Product Details Gallery,
   Customer/Seller/Admin Auth (Strict NO auto-login on registration)
   ===================================================================== */

const COLLECTIONS = [
    ["Women's Fashion", "Sarees, Kurtis, Chudidars, Jeans, Tops & Dresses"],
    ["Men's Fashion", "Shirts, T-Shirts, Jeans, Trousers & Kurtas"],
    ["Footwear", "Shoes, Sneakers, Heels, Sandals & Slippers"],
    ["Watches", "Women's, Men's, Smart & Traditional Watches"],
    ["Jewellery and Accessories", "Earrings, Chains, Bangles, Bags, Wallets & Shades"],
    ["Home and Crafts", "Decor, Wall Hangings, Lamps, Gifts & Handmade Art"],
    ["Devotional Collection", "Buddha, Murugan, Shiva Statues & Pooja Essentials"],
    ["Kitchen & Living", "Utensils, Ladles, Spoons, Tools & Storage"]
];

async function renderHome() {
    showLoading();
    const [cats, products] = await Promise.all([
        api('/categories'),
        api('/products?sort=newest')
    ]);
    state.categories = cats;

    const pickByParent = (pc, n = 4) => products.filter(p => p.parentCategory === pc).slice(0, n);
    const women = pickByParent("Women's Fashion", 4);
    const mensAndWatches = [...pickByParent("Men's Fashion", 2), ...pickByParent("Watches", 2)];
    const footwearAndAcc = [...pickByParent("Footwear", 2), ...pickByParent("Jewellery and Accessories", 2)];
    const homeAndDev = [...pickByParent("Home and Crafts", 2), ...pickByParent("Devotional Collection", 2)];

    appEl().innerHTML = `
    <section class="hero">
        <div>
            <p class="eyebrow">ROYAL BLUE MARKETPLACE · ${cats.length} CATEGORIES</p>
            <h1>Fashion, Watches, Crafts<br>&amp; <span>Everyday Luxury.</span></h1>
            <p class="lead">Discover sarees, kurtis, men's wear, sneakers, smart watches, jewellery, handmade decor, devotional idols, and kitchen essentials — all in one trusted multi-vendor marketplace.</p>
            <div class="hero-cta">
                <a class="btn btn-sky" href="#/products">Explore All ${products.length}+ Products →</a>
                <a class="btn btn-outline" href="#/register/seller" style="background:rgba(255,255,255,0.14);color:#fff;border-color:rgba(185,221,245,0.5);">Become a Seller</a>
            </div>
        </div>
        <div class="hero-metrics">
            <div class="hero-metric"><strong>${products.length}+</strong><span>Curated Products</span></div>
            <div class="hero-metric"><strong>${cats.length}</strong><span>Shop Categories</span></div>
            <div class="hero-metric"><strong>8</strong><span>Grand Collections</span></div>
            <div class="hero-metric"><strong>5% Flat</strong><span>Seller Commission</span></div>
        </div>
    </section>

    <section class="section-block">
        <div class="section-head">
            <div>
                <p class="eyebrow eyebrow-dark">DISCOVER BY COLLECTION</p>
                <h2>Shop 8 Grand Collections</h2>
            </div>
            <a class="link-btn" href="#/products">Browse full catalog →</a>
        </div>
        <div class="collection-grid">
            ${COLLECTIONS.map(([name, desc]) => {
                const count = products.filter(p => p.parentCategory === name).length;
                return `<div class="collection-card" onclick="navigate('#/products?parentCategory=${encodeURIComponent(name)}')">
                    <small>${count} PRODUCTS</small>
                    <strong>${esc(name)}</strong>
                    <small>${esc(desc)}</small>
                </div>`;
            }).join('')}
        </div>
    </section>

    ${women.length ? `
    <section class="section-block">
        <div class="section-head">
            <div><p class="eyebrow eyebrow-dark">TRENDING NOW</p><h2>Women's Fashion</h2></div>
            <a class="btn btn-outline btn-sm" href="#/products?parentCategory=${encodeURIComponent("Women's Fashion")}">View All</a>
        </div>
        <div class="product-grid">${women.map(productCardHtml).join('')}</div>
    </section>` : ''}

    ${mensAndWatches.length ? `
    <section class="section-block">
        <div class="section-head">
            <div><p class="eyebrow eyebrow-dark">STYLE &amp; PRECISION</p><h2>Men's Fashion &amp; Watches</h2></div>
            <a class="btn btn-outline btn-sm" href="#/products?parentCategory=${encodeURIComponent("Watches")}">Shop Watches</a>
        </div>
        <div class="product-grid">${mensAndWatches.map(productCardHtml).join('')}</div>
    </section>` : ''}

    ${footwearAndAcc.length ? `
    <section class="section-block">
        <div class="section-head">
            <div><p class="eyebrow eyebrow-dark">STEP &amp; SHINE</p><h2>Footwear &amp; Signature Jewellery</h2></div>
            <a class="btn btn-outline btn-sm" href="#/products?parentCategory=${encodeURIComponent("Jewellery and Accessories")}">Shop Jewellery</a>
        </div>
        <div class="product-grid">${footwearAndAcc.map(productCardHtml).join('')}</div>
    </section>` : ''}

    ${homeAndDev.length ? `
    <section class="section-block">
        <div class="section-head">
            <div><p class="eyebrow eyebrow-dark">SERENE LIVING</p><h2>Home Crafts &amp; Devotional Collection</h2></div>
            <a class="btn btn-outline btn-sm" href="#/products?parentCategory=${encodeURIComponent("Devotional Collection")}">Explore Devotional</a>
        </div>
        <div class="product-grid">${homeAndDev.map(productCardHtml).join('')}</div>
    </section>` : ''}
    `;
}

async function renderProducts(params) {
    showLoading();
    if (!state.categories.length) state.categories = await api('/categories');
    let categoryId = params.get('categoryId') || '';
    const parentCategory = params.get('parentCategory') || '';
    const catName = params.get('category');
    if (!categoryId && catName) {
        const match = state.categories.find(c => c.name.toLowerCase() === catName.toLowerCase());
        if (match) categoryId = String(match.id);
    }
    const q = params.get('q') || '';
    const maxPrice = params.get('maxPrice') || '';
    const sort = params.get('sort') || 'newest';

    const qs = new URLSearchParams();
    if (q) qs.set('q', q);
    if (categoryId) qs.set('categoryId', categoryId);
    if (parentCategory) qs.set('parentCategory', parentCategory);
    if (maxPrice) qs.set('maxPrice', maxPrice);
    qs.set('sort', sort);

    const products = await api('/products?' + qs.toString());
    const parentOptions = [...new Set(state.categories.map(c => c.parentCategory).filter(Boolean))].sort();
    const visibleCats = parentCategory
        ? state.categories.filter(c => c.parentCategory === parentCategory)
        : state.categories;

    appEl().innerHTML = `
    <div class="section-head">
        <div>
            <p class="eyebrow eyebrow-dark">${parentCategory ? esc(parentCategory.toUpperCase()) : 'THE CATALOG'}</p>
            <h2>${parentCategory ? esc(parentCategory) : 'Shop MivoraShop'}</h2>
            <p>${products.length} product(s) found</p>
        </div>
    </div>

    <div class="card mb-2">
        <form class="filter-bar" style="grid-template-columns:1.3fr 1fr 1fr 0.7fr 0.85fr auto;" onsubmit="applyProductFilters(event)">
            <div class="field">
                <label>Search</label>
                <input type="search" name="q" value="${esc(q)}" placeholder="Saree, watch, buddha, earrings…">
            </div>
            <div class="field">
                <label>Collection</label>
                <select name="parentCategory">
                    <option value="">All Collections</option>
                    ${parentOptions.map(pc => `<option value="${esc(pc)}" ${pc === parentCategory ? 'selected' : ''}>${esc(pc)}</option>`).join('')}
                </select>
            </div>
            <div class="field">
                <label>Category</label>
                <select name="categoryId">
                    <option value="">All Categories</option>
                    ${visibleCats.map(c => `<option value="${c.id}" ${String(c.id) === String(categoryId) ? 'selected' : ''}>${esc(c.name)} (${c.productCount})</option>`).join('')}
                </select>
            </div>
            <div class="field">
                <label>Max Price</label>
                <select name="maxPrice">
                    <option value="" ${!maxPrice ? 'selected' : ''}>Any</option>
                    <option value="500" ${maxPrice === '500' ? 'selected' : ''}>Under ₹500</option>
                    <option value="1000" ${maxPrice === '1000' ? 'selected' : ''}>Under ₹1,000</option>
                    <option value="1500" ${maxPrice === '1500' ? 'selected' : ''}>Under ₹1,500</option>
                </select>
            </div>
            <div class="field">
                <label>Sort By</label>
                <select name="sort">
                    <option value="newest" ${sort === 'newest' ? 'selected' : ''}>Newest</option>
                    <option value="price_asc" ${sort === 'price_asc' ? 'selected' : ''}>Price: Low → High</option>
                    <option value="price_desc" ${sort === 'price_desc' ? 'selected' : ''}>Price: High → Low</option>
                    <option value="name_asc" ${sort === 'name_asc' ? 'selected' : ''}>Name: A → Z</option>
                </select>
            </div>
            <div style="display:flex;gap:8px;">
                <button class="btn btn-primary" type="submit">Apply</button>
                <button class="btn btn-outline" type="button" onclick="navigate('#/products')">Reset</button>
            </div>
        </form>
    </div>

    ${products.length
        ? `<div class="product-grid">${products.map(productCardHtml).join('')}</div>`
        : `<div class="card empty-state"><h3>No matching products found</h3><p>Try clearing your filters or picking another collection.</p><button class="btn btn-primary mt-2" onclick="navigate('#/products')">View All Products</button></div>`}
    `;
}

function applyProductFilters(e) {
    e.preventDefault();
    const fd = new FormData(e.target);
    const qs = new URLSearchParams();
    ['q','parentCategory','categoryId','maxPrice','sort'].forEach(k => {
        const v = (fd.get(k) || '').toString().trim();
        if (v) qs.set(k, v);
    });
    navigate('#/products' + (qs.toString() ? '?' + qs.toString() : ''));
}

async function renderProductDetail(id) {
    showLoading();
    const p = await api('/products/' + id);
    const related = (await api('/products?categoryId=' + p.categoryId)).filter(x => x.id !== p.id).slice(0, 4);
    const sellPrice = Number(p.effectivePrice ?? p.discountedPrice ?? p.price ?? 0);
    const comparePrice = Number(p.originalPrice && Number(p.originalPrice) > sellPrice
        ? p.originalPrice : (p.discountedPrice && Number(p.price) > sellPrice ? p.price : 0));
    const discount = comparePrice > sellPrice ? Math.round((1 - sellPrice / comparePrice) * 100) : 0;
    const inStock = Number(p.stock) > 0;
    const gallery = (p.images && p.images.length) ? p.images : [p.imageUrl || '/images/products/default-product.svg'];
    const sizes = (p.sizes || '').split(',').map(s => s.trim()).filter(Boolean);
    const colors = (p.colors || '').split(',').map(c => c.trim()).filter(Boolean);

    appEl().innerHTML = `
    <div class="mb-2"><a class="link-btn" href="#/products">← Back to Products</a></div>
    <div class="card">
        <div class="detail-grid">
            <div>
                <div class="detail-img">
                    <img id="detailMainImg" src="${esc(gallery[0])}" alt="${esc(p.name)}">
                </div>
                ${gallery.length > 1 ? `
                <div class="gallery-thumbs">
                    ${gallery.map((u, idx) => `<img class="gallery-thumb ${idx === 0 ? 'active' : ''}" src="${esc(u)}" onclick="swapDetailImage(this, '${esc(u)}')">`).join('')}
                </div>` : ''}
            </div>
            <div>
                <p class="eyebrow eyebrow-dark">${esc(p.parentCategory || '')} ${p.parentCategory ? '·' : ''} ${esc(p.categoryName)}</p>
                <h1 style="margin:0 0 8px;font-size:28px;color:var(--navy);">${esc(p.name)}</h1>
                <p class="muted" style="margin:0 0 14px;">Sold by <strong>${esc(p.shopName)}</strong> ${p.brand ? ' · Brand: ' + esc(p.brand) : ''} ${p.sku ? ' · SKU: ' + esc(p.sku) : ''}</p>
                <div style="display:flex;align-items:baseline;gap:12px;margin:16px 0;">
                    <span class="detail-price">${money(sellPrice)}</span>
                    ${discount > 0 ? `<span class="price-old" style="font-size:18px;">${money(comparePrice)}</span><span class="badge badge-completed">${discount}% OFF</span>` : ''}
                </div>
                <div class="meta-pills">
                    <span class="meta-pill">${inStock ? `✓ In Stock (${p.stock} available)` : '✗ Out of Stock'}</span>
                    <span class="meta-pill">Free Delivery</span>
                    <span class="meta-pill">COD &amp; Demo Online Pay</span>
                </div>
                ${sizes.length ? `<div class="mt-2"><small class="muted" style="font-weight:700;display:block;margin-bottom:6px;">AVAILABLE SIZES</small><div style="display:flex;flex-wrap:wrap;gap:6px;">${sizes.map(s => `<span class="variant-chip">${esc(s)}</span>`).join('')}</div></div>` : ''}
                ${colors.length ? `<div class="mt-2"><small class="muted" style="font-weight:700;display:block;margin-bottom:6px;">AVAILABLE COLOURS</small><div style="display:flex;flex-wrap:wrap;gap:6px;">${colors.map(c => `<span class="variant-chip">${esc(c)}</span>`).join('')}</div></div>` : ''}
                <p style="margin:18px 0;color:var(--text);font-size:15px;">${esc(p.description)}</p>
                <div style="display:flex;gap:12px;align-items:center;flex-wrap:wrap;margin-top:22px;">
                    <div class="field" style="width:92px;">
                        <label>Qty</label>
                        <input id="detailQty" type="number" min="1" max="${Math.max(1, p.stock)}" value="1" ${inStock ? '' : 'disabled'}>
                    </div>
                    <button class="btn btn-primary" style="margin-top:20px;padding:12px 26px;" ${inStock ? '' : 'disabled'} onclick="addDetailToCart(${p.id})">
                        ${inStock ? 'Add to Cart' : 'Out of Stock'}
                    </button>
                    <button class="btn btn-outline" style="margin-top:20px;padding:12px 20px;" ${inStock ? '' : 'disabled'} onclick="buyNow(${p.id})">
                        Buy Now
                    </button>
                </div>
            </div>
        </div>
    </div>

    ${related.length ? `
    <section class="section-block">
        <div class="section-head"><div><h2>More in ${esc(p.categoryName)}</h2></div></div>
        <div class="product-grid">${related.map(productCardHtml).join('')}</div>
    </section>` : ''}
    `;
}

function swapDetailImage(thumb, url) {
    document.getElementById('detailMainImg').src = url;
    thumb.parentElement.querySelectorAll('.gallery-thumb').forEach(x => x.classList.remove('active'));
    thumb.classList.add('active');
}

async function addDetailToCart(productId) {
    const qty = Number(document.getElementById('detailQty')?.value || 1);
    await quickAddToCart(productId, qty);
}

async function buyNow(productId) {
    const qty = Number(document.getElementById('detailQty')?.value || 1);
    const ok = await quickAddToCart(productId, qty);
    if (ok) navigate('#/cart');
}

// ================= AUTH VIEWS =================
function renderLoginView(role, noticeMsg = '') {
    const meta = {
        CUSTOMER: {
            title: 'Customer Sign In',
            aside: 'Welcome back to MivoraShop',
            sub: 'Sign in to shop 110+ products across fashion, watches, footwear, jewellery, home crafts & devotional collections.',
            points: ['Fast checkout with COD or Simulated Online Pay', 'Track every order from confirmation to delivery', 'Manage delivery addresses and order updates'],
            registerHref: '#/register/customer',
            registerLabel: 'Create a customer account'
        },
        SELLER: {
            title: 'Seller Studio Sign In',
            aside: 'Grow your brand on MivoraShop',
            sub: 'Sign in using your registered seller email and password to manage your products, orders, and earnings.',
            points: ['Multi-image product CRUD with sizes & colours', 'Discounted pricing & inventory alerts', 'Automatic 5% commission & earning notifications'],
            registerHref: '#/register/seller',
            registerLabel: 'Register as a seller'
        },
        ADMIN: {
            title: 'Admin Control Sign In',
            aside: 'MivoraShop Command Center',
            sub: 'Restricted portal for platform administrators overseeing users, sellers, catalog, and finance.',
            points: ['Approve or reject seller applications', 'Live JDBC-powered revenue & commission reports', 'Full order, product & account governance'],
            registerHref: null,
            registerLabel: null
        }
    }[role];

    appEl().innerHTML = `
    <div class="auth-wrap">
        <div class="auth-aside">
            <div>
                <p class="eyebrow">${role} PORTAL</p>
                <h2>${meta.aside}</h2>
                <p>${meta.sub}</p>
                <ul class="auth-list">${meta.points.map(pt => `<li>✦ ${pt}</li>`).join('')}</ul>
            </div>
            <div style="margin-top:32px;font-size:12px;color:var(--ice);display:flex;gap:14px;flex-wrap:wrap;">
                <a href="#/login/customer">Customer Login</a>
                <a href="#/login/seller">Seller Login</a>
                <a href="#/admin/login">Admin Login</a>
            </div>
        </div>
        <div class="auth-panel">
            <h3>${meta.title}</h3>
            <p class="sub">Enter your registered email and password to continue.</p>
            ${noticeMsg ? `<div class="form-success">${esc(noticeMsg)}</div>` : ''}
            <div id="authErr"></div>
            <form onsubmit="handleLogin(event, '${role}')">
                <div class="field mb-2">
                    <label>Email Address</label>
                    <input type="email" name="email" required placeholder="you@example.com">
                </div>
                <div class="field mb-2">
                    <label>Password</label>
                    <div style="display:flex;gap:8px;align-items:center;">
                        <input id="loginPasswordInput" type="password" name="password" required placeholder="Enter password" style="flex:1;">
                        <button class="btn btn-outline btn-sm" type="button" onclick="const el=document.getElementById('loginPasswordInput');el.type=el.type==='password'?'text':'password';this.textContent=el.type==='password'?'Show':'Hide';">Show</button>
                    </div>
                </div>
                <button class="btn btn-primary btn-full mt-2" type="submit">Sign In</button>
            </form>
            ${meta.registerHref ? `<p class="muted mt-3" style="font-size:13.5px;">New here? <a class="link-btn" href="${meta.registerHref}">${meta.registerLabel}</a></p>` : `<p class="muted mt-3" style="font-size:12.5px;">Admin accounts are provisioned via environment variables.</p>`}
        </div>
    </div>`;
}

async function handleLogin(e, expectedRole) {
    e.preventDefault();
    const errEl = document.getElementById('authErr');
    errEl.innerHTML = '';
    const fd = Object.fromEntries(new FormData(e.target));
    fd.email = (fd.email || '').trim().toLowerCase();
    fd.expectedRole = expectedRole;
    try {
        state.user = await api('/auth/login', { method: 'POST', body: JSON.stringify(fd) });
        await refreshCartCount();
        updateNavbar();
        toast(`Welcome back, ${state.user.fullName}!`, 'success');
        if (state.user.role === 'ADMIN') navigate('#/admin/dashboard');
        else if (state.user.role === 'SELLER') navigate('#/seller/dashboard');
        else navigate('#/'); // Customer redirects to homepage after login
    } catch (err) {
        errEl.innerHTML = `<div class="form-error">${esc(err.message)}</div>`;
    }
}

function renderCustomerRegister() {
    appEl().innerHTML = `
    <div class="auth-wrap">
        <div class="auth-aside">
            <div>
                <p class="eyebrow">JOIN MIVORASHOP</p>
                <h2>Create your Customer account</h2>
                <p>After registration, you will be redirected to sign in with your registered email and password.</p>
                <ul class="auth-list">
                    <li>✦ Secure BCrypt-hashed credentials</li>
                    <li>✦ Instant cart &amp; saved address book</li>
                    <li>✦ COD &amp; simulated online payments</li>
                </ul>
            </div>
            <p style="font-size:12.5px;color:var(--ice);margin-top:28px;">Want to sell? <a href="#/register/seller" style="color:var(--sky);font-weight:700;">Register as a Seller →</a></p>
        </div>
        <div class="auth-panel">
            <h3>Customer Registration</h3>
            <p class="sub">Fill in your details below to create your account.</p>
            <div id="regErr"></div>
            <form class="form-grid" onsubmit="handleCustomerRegister(event)">
                <div class="field span-2"><label>Full Name</label><input name="fullName" required maxlength="120" placeholder="Priya Sharma"></div>
                <div class="field"><label>Email</label><input type="email" name="email" required placeholder="priya@example.com"></div>
                <div class="field"><label>Mobile Number</label><input type="tel" name="phone" required placeholder="9876543210"></div>
                <div class="field span-2"><label>Delivery Address</label><textarea name="address" required placeholder="House/Flat No, Street, City, State, Pincode"></textarea></div>
                <div class="field"><label>Password</label><input type="password" name="password" minlength="6" required placeholder="Min. 6 characters"></div>
                <div class="field"><label>Confirm Password</label><input type="password" name="confirmPassword" minlength="6" required placeholder="Re-enter password"></div>
                <div class="span-2"><button class="btn btn-primary btn-full" type="submit">Create Customer Account</button></div>
            </form>
            <p class="muted mt-2" style="font-size:13.5px;">Already registered? <a class="link-btn" href="#/login/customer">Sign in</a></p>
        </div>
    </div>`;
}

async function handleCustomerRegister(e) {
    e.preventDefault();
    const errEl = document.getElementById('regErr');
    errEl.innerHTML = '';
    const body = Object.fromEntries(new FormData(e.target));
    body.email = (body.email || '').trim().toLowerCase();
    try {
        const res = await api('/auth/register/customer', { method: 'POST', body: JSON.stringify(body) });
        toast('Registration successful! Please log in.', 'success');
        // Strictly NO auto-login -> redirect to Login page with confirmation banner
        renderLoginView('CUSTOMER', res.message || 'Registration successful! Please log in with your email and password.');
        window.history.replaceState(null, '', '#/login/customer');
    } catch (err) {
        errEl.innerHTML = `<div class="form-error">${esc(err.message)}</div>`;
    }
}

function renderSellerRegister() {
    appEl().innerHTML = `
    <div class="auth-wrap">
        <div class="auth-aside">
            <div>
                <p class="eyebrow">SELLER ONBOARDING</p>
                <h2>Open your MivoraShop store</h2>
                <p>Register your shop details below. Once registered, sign in on the Seller Login page with your exact email and password to access your Seller Dashboard.</p>
                <ul class="auth-list">
                    <li>✦ Dedicated Seller Studio &amp; multi-image uploads</li>
                    <li>✦ 59 categories across 8 collections</li>
                    <li>✦ Transparent 5% commission ledger</li>
                </ul>
            </div>
            <p style="font-size:12.5px;color:var(--ice);margin-top:28px;">Already registered? <a href="#/login/seller" style="color:var(--sky);font-weight:700;">Seller Sign In →</a></p>
        </div>
        <div class="auth-panel">
            <h3>Seller Registration</h3>
            <p class="sub">Create your seller account and start selling right away.</p>
            <div id="sregMsg"></div>
            <form class="form-grid" onsubmit="handleSellerRegister(event)">
                <div class="field"><label>Seller Name</label><input name="sellerName" required maxlength="120" placeholder="Your full name"></div>
                <div class="field"><label>Shop Name</label><input name="shopName" required maxlength="150" placeholder="Sapphire Craft Studio"></div>
                <div class="field"><label>Email</label><input type="email" name="email" required placeholder="shop@example.com"></div>
                <div class="field"><label>Mobile Number</label><input type="tel" name="phone" required placeholder="9876543210"></div>
                <div class="field span-2"><label>Business / Shop Address</label><textarea name="address" required placeholder="Shop address, city, state, pincode"></textarea></div>
                <div class="field span-2"><label>Business Details</label><input name="businessDetails" placeholder="Categories you sell, craft/GST details"></div>
                <div class="field span-2">
                    <label>Business Document Upload (Optional: PDF/JPG/PNG, max 5 MB)</label>
                    <input type="file" accept=".pdf,image/*" onchange="uploadSellerDocument(event)">
                    <input type="hidden" name="businessDocument" id="sellerDocUrl">
                    <small id="sellerDocStatus" class="muted"></small>
                </div>
                <div class="field"><label>Password</label><input type="password" name="password" minlength="6" required></div>
                <div class="field"><label>Confirm Password</label><input type="password" name="confirmPassword" minlength="6" required></div>
                <div class="span-2"><button class="btn btn-teal btn-full" type="submit">Submit Seller Application</button></div>
            </form>
        </div>
    </div>`;
}

async function uploadSellerDocument(e) {
    const file = e.target.files?.[0];
    const st = document.getElementById('sellerDocStatus');
    if (!file) return;
    st.textContent = 'Uploading…';
    const fd = new FormData();
    fd.append('file', file);
    try {
        const res = await api('/auth/upload-document', { method: 'POST', body: fd });
        document.getElementById('sellerDocUrl').value = res.documentUrl;
        st.innerHTML = `<span style="color:var(--success);font-weight:600;">✓ Uploaded: ${esc(file.name)}</span>`;
    } catch (err) {
        st.innerHTML = `<span style="color:var(--danger);font-weight:600;">${esc(err.message)}</span>`;
    }
}

async function handleSellerRegister(e) {
    e.preventDefault();
    const el = document.getElementById('sregMsg');
    el.innerHTML = '';
    const body = Object.fromEntries(new FormData(e.target));
    body.email = (body.email || '').trim().toLowerCase();
    try {
        const res = await api('/auth/register/seller', { method: 'POST', body: JSON.stringify(body) });
        toast('Seller registration successful! Please sign in.', 'success');
        // Strictly NO auto-login -> redirect to Seller Login with success message
        renderLoginView('SELLER', res.message || 'Seller registration successful! Please log in with your registered email and password.');
        window.history.replaceState(null, '', '#/login/seller');
    } catch (err) {
        el.innerHTML = `<div class="form-error">${esc(err.message)}</div>`;
    }
}
