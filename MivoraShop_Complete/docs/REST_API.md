# MivoraShop — REST API Documentation

Base URL: `http://localhost:8080/api`  
Authentication: Session cookie (`MIVORASHOP_SESSION`, `HttpOnly`, `SameSite=Lax`).  
Errors return consistent JSON:
```json
{
  "timestamp": "2026-12-30T10:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Human-readable error detail",
  "fieldErrors": { "email": "Enter a valid email" }
}
```

## 1. Public Catalog & Health

| Method | Endpoint | Query / Body | Description |
|---|---|---|---|
| GET | `/api/health` | — | Health status check |
| GET | `/api/categories` | — | Active categories with product counts |
| GET | `/api/products` | `q`, `categoryId`, `minPrice`, `maxPrice`, `sort` (`newest`, `price_asc`, `price_desc`, `name_asc`) | Search, filter, and sort active products |
| GET | `/api/products/{id}` | — | Single product details |

## 2. Authentication & Profile

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register/customer` | Public | Register customer (creates cart, logs in) |
| POST | `/api/auth/register/seller` | Public | Register seller (`PENDING` until admin approval) |
| POST | `/api/auth/login` | Public | Login (`email`, `password`, optional `expectedRole`) |
| POST | `/api/auth/logout` | Session | Invalidate current session |
| GET | `/api/auth/me` | Session | Current user session view & unread count |
| PUT | `/api/auth/profile` | Session | Update own name, phone, address/shop info |

## 3. Customer, Addresses & Cart (`CUSTOMER` role)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/customer/dashboard` | Live customer metrics (JDBC) |
| GET | `/api/addresses` | List customer's saved addresses |
| POST | `/api/addresses` | Create address |
| PUT | `/api/addresses/{id}` | Update owned address |
| DELETE | `/api/addresses/{id}` | Delete owned address |
| GET | `/api/cart` | View cart with server-calculated subtotal & total |
| POST | `/api/cart/items` | Add item (`productId`, `quantity`) with stock check |
| PUT | `/api/cart/items/{id}` | Update item quantity |
| DELETE | `/api/cart/items/{id}` | Remove item |
| DELETE | `/api/cart` | Clear cart |

## 4. Orders & Simulated Payments (`CUSTOMER` role)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/orders/checkout` | Transactional checkout (`addressId` or inline shipping, `paymentMethod`: `COD` / `SIMULATED_ONLINE` / `DEMO_QR`, `idempotencyKey`) |
| GET | `/api/orders/my-orders` | Customer order history |
| GET | `/api/orders/{id}` | Detailed order view (ownership checked) |
| PUT | `/api/orders/{id}/shipping` | Update shipping details before processing |
| POST | `/api/orders/{id}/cancel` | Cancel eligible order & restore stock |
| POST | `/api/payments/orders/{orderId}/simulate` | Simulate `SUCCESS` or `FAILED` online/QR payment (demo only, credits sellers transactionally on success) |

## 5. Seller Studio (`SELLER` role, `APPROVED`)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/seller/dashboard` | Seller KPIs (JDBC) & shop profile |
| GET | `/api/seller/products` | List seller's own products |
| GET | `/api/seller/products/{id}` | Get owned product details |
| POST | `/api/seller/products` | Create product |
| PUT | `/api/seller/products/{id}` | Update owned product |
| PATCH | `/api/seller/products/{id}/status` | Toggle `ACTIVE` / `INACTIVE` |
| DELETE | `/api/seller/products/{id}` | Delete product (soft-deletes if linked to orders) |
| POST | `/api/seller/products/upload-image` | Multipart image upload (JPG/PNG/WEBP/GIF, max 5 MB) |
| GET | `/api/seller/orders` | Incoming order items with earning & commission breakdown |
| PUT | `/api/seller/orders/{orderItemId}/status` | Update status (`CONFIRMED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `COMPLETED`) |
| POST | `/api/seller/orders/{orderItemId}/collect-cod` | Mark COD payment collected & credit seller atomically |
| GET | `/api/seller/earnings` | Credited vs pending earnings & unsettled items |
| GET | `/api/seller/transactions` | Credited seller transaction ledger |

## 6. Admin Console (`ADMIN` role)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/admin/dashboard` | Live platform KPIs + category & seller breakdown (JDBC) |
| GET | `/api/admin/customers` | List all customers with order counts |
| PUT | `/api/admin/customers/{id}` | Update customer info/status |
| PATCH | `/api/admin/customers/{id}/status` | Activate / deactivate customer |
| GET | `/api/admin/sellers` | List all sellers with product counts, sales & earnings |
| POST | `/api/admin/sellers/{id}/approve` | Approve pending seller |
| POST | `/api/admin/sellers/{id}/reject` | Reject seller |
| GET | `/api/admin/sellers/{id}/products` | View seller's catalog |
| GET | `/api/admin/categories` | List all categories |
| POST | `/api/admin/categories` | Create new category |
| GET | `/api/admin/products` | List all products |
| PUT | `/api/admin/products/{id}` | Update any product |
| DELETE | `/api/admin/products/{id}` | Remove product |
| GET | `/api/admin/orders` | List all orders |
| POST | `/api/admin/orders/{id}/cancel` | Cancel eligible order |
| POST | `/api/admin/orders/{id}/mark-cod-paid` | Record COD collection & credit sellers |
| GET | `/api/admin/reports/financial` | Financial overview, seller breakdown, category report, transactions |

## 7. Notifications (Any Authenticated Role)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/notifications` | List notifications for logged-in user |
| GET | `/api/notifications/unread-count` | Unread badge count |
| POST | `/api/notifications/{id}/read` | Mark notification read |
| POST | `/api/notifications/read-all` | Mark all notifications read |
