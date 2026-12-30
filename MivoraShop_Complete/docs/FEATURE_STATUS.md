# Feature status and remaining implementation

## Implemented in this runnable MVP

- Customer/seller registration, login/logout, BCrypt password hashes
- Session-based user identity
- Customer, seller and admin role checks in API handlers
- Seller pending/approved lifecycle
- Product listing and seller-owned product creation/update/unpublish
- Category listing and admin category creation
- Cart add/list/remove
- Checkout with stock validation/decrement, order and order-item snapshots
- COD and simulated payment status
- Customer order history
- Seller product and order-item views
- Admin pending-seller approval and order listing

## Not yet implemented from the full PRD

- Address CRUD and address selection at checkout
- Multiple role assignments per account
- Product image file upload and image moderation
- Product variants/SKUs
- Inventory movement ledger, reservations and automatic reorder
- Wishlist
- Product search/filter/sort and comparison UI
- Product reviews with purchase verification
- Coupon rules and usage tracking
- Real payment provider integration and webhook verification
- Seller-specific suborders and per-seller fulfilment lifecycle
- Shipment tracking, delivery partner integration and ETA
- Cancellation eligibility, returns, refunds
- Notifications and price/back-in-stock alerts
- Support tickets
- Commission calculations and payouts
- Revenue analytics, reports and audit logs
- Demand forecasting, recommendations and fraud-risk scoring
- Automated unit/integration/security test suite
- Production deployment configuration and observability

These should be delivered in subsequent tested modules. The project is intentionally a functioning MVP foundation rather than fabricated completion of unimplemented requirements.
