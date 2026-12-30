# MivoraShop — Premium Royal Blue Multi-Vendor E-Commerce Platform

A complete full-stack Java e-commerce platform built with **HTML5, CSS3, JavaScript, Java 21, Spring Boot 3.5.7, Spring Data JPA / Hibernate ORM, JDBC (`JdbcTemplate`), Jakarta Validation, BCrypt Password Hashing (`spring-security-crypto`), and MySQL 8.x**.

---

## Key Features

- **Premium Royal Blue UI** — Responsive SPA covering 27+ views across Public, Customer, Seller, and Admin portals using the exact Royal Blue palette (`#071B3A`, `#123F8C`, `#2563EB`, `#38BDF8`, `#087E8B`, `#6AADE4`, `#B9DDF5`, `#EAF4FC`, `#FFFFFF`).
- **3 Separate Roles with RBAC** — Customer, Seller, and Admin with separate login/registration portals and server-side session authorization (`AuthInterceptor` + `AuthContext`).
- **60 Realistic Sample Products (≤ ₹1,000)** — 5 products in each of the 12 categories (Earrings, Bangles, Bracelets, Rings, Necklaces, Hair Accessories, Kitchen Utensils, Ladles, Spoons, Kitchen Tools, Home Essentials, Storage Accessories), complete with local studio SVG visuals.
- **Transactional Checkout & Inventory Locking** — Pessimistic row-level locking on stock (`findByIdForUpdate`), server-side price verification, idempotency key protection against duplicate orders, unique `MIV-YYYYMMDD-XXXXXX` order IDs.
- **Payments & Simulations** — Cash on Delivery (`COD`), Simulated Online Payment (`SIMULATED_ONLINE`), and Demo QR Payment (`DEMO_QR`). Online/QR payments are clearly labeled as simulations (no real money charged).
- **5% Flat Commission & Duplicate-Safe Seller Earnings** — Controlled database transactions with `UNIQUE(order_item_id)` + pessimistic seller lock create `seller_transactions`, update balances, send `"Amount Credited"` notifications, and keep COD pending until collection.
- **Real Image Uploads** — Sellers can upload JPG/PNG/WEBP/GIF product images (up to 5 MB) stored in `uploads/products/` and served at `/uploads/products/**`.
- **Hybrid ORM + JDBC Layer** — Hibernate handles all entity CRUD; `AnalyticsJdbcDao` uses `JdbcTemplate` for optimized SQL reporting across Admin, Seller, and Customer dashboards.
- **14 Normalized MySQL Tables** — `users`, `customers`, `sellers`, `admins`, `categories`, `products`, `carts`, `cart_items`, `addresses`, `orders`, `order_items`, `payments`, `seller_transactions`, `notifications`.

---

## Setup & Execution Instructions

### 1. Database Setup (MySQL 8.x)
Run the schema script in MySQL Workbench or CLI:
```sql
source database/schema.sql;
```
Optionally load the standalone sample SQL script (Spring Boot also seeds the 12 categories, 3 approved sample sellers, and 60 products automatically on first startup if `products` is empty):
```sql
source database/sample_data.sql;
```

### 2. Configure Environment Variables
Defaults in `src/main/resources/application.properties`:
- `PORT` = `8080`
- `DB_URL` = `jdbc:mysql://localhost:3306/mivorashop_db?...`
- `DB_USERNAME` = `root`
- `DB_PASSWORD` = `pass123` (override via `DB_PASSWORD` env var in production)

#### Default Admin Account Setup (No Hardcoded Credentials)
Set these environment variables before starting the app to create your first Admin account once:

**Windows PowerShell:**
```powershell
$env:APP_ADMIN_EMAIL="admin@mivorashop.com"
$env:APP_ADMIN_PASSWORD="StrongAdminPassword123!"
$env:APP_ADMIN_NAME="MivoraShop Admin"
$env:APP_DEMO_SELLER_PASSWORD="DemoSellerPassword123!"
```
> Setting `APP_DEMO_SELLER_PASSWORD` is optional; if set during initial seeding, the 3 pre-seeded approved sellers (`jewels.partner@mivorashop.local`, `kitchen.partner@mivorashop.local`, `home.partner@mivorashop.local`) will use that password. You can also register any new seller via `#/register/seller` and approve them in the Admin Console!

### 3. Run the Application
**Option A — Eclipse IDE:**
1. File → Import → Maven → Existing Maven Projects → select `MivoraShop_Complete`.
2. Right-click project → Maven → Update Project (Java 21).
3. Run `MivoraShopApplication.java` → Run As → Java Application.

**Option B — Maven CLI:**
```powershell
mvn spring-boot:run
```

Open **`http://localhost:8080`** in your browser.

---

## Project Structure

```
MivoraShop_Complete/
├── pom.xml
├── README.md
├── database/
│   ├── schema.sql                  # 14-table relational DDL
│   └── sample_data.sql             # 12 categories, 3 sellers, 60 products (<= ₹1,000)
├── docs/
│   └── REST_API.md                 # Complete REST API reference
└── src/main/
    ├── java/com/mivorashop/
    │   ├── MivoraShopApplication.java
    │   ├── config/                 # AuthContext, AuthInterceptor, SecurityConfig, BootstrapConfig
    │   ├── controller/             # 8 REST controllers
    │   ├── dao/                    # AnalyticsJdbcDao (JdbcTemplate custom SQL)
    │   ├── dto/                    # Jakarta-validated Request/Response records
    │   ├── entity/                 # 14 JPA entities
    │   ├── exception/              # ApiException, GlobalExceptionHandler
    │   ├── repository/             # 14 Spring Data JPA repositories
    │   └── service/                # 10 transactional business services
    └── resources/
        ├── application.properties
        └── static/
            ├── index.html
            ├── css/styles.css      # Royal Blue Design System
            ├── js/                 # api.js, views-public.js, views-customer.js, views-seller.js, views-admin.js, app.js
            └── images/products/    # 60 unique SVG studio visuals + default-product.svg
```

---

## Security Notes
- Passwords hashed with **BCrypt** (`spring-security-crypto`).
- **Session Fixation Protection**: new session created on every login.
- **Role-Based Access Control**: `AuthInterceptor` validates every `/api/**` request against server-side session role.
- **Note on Spring Security starter**: To ensure reliable offline compilation with the local Maven repository cache (Spring Boot `3.5.7`), this project uses `spring-security-crypto` (`6.5.6`) paired with a strict server-side `HandlerInterceptor` (`AuthInterceptor`). Before public internet deployment, add `spring-boot-starter-security` with CSRF tokens, HTTPS, and rate limiting.
