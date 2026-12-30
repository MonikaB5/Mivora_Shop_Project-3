package com.mivorashop.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Custom JDBC DAO for high-performance SQL reporting and analytics queries.
 * Complements Spring Data JPA / Hibernate ORM CRUD operations.
 */
@Repository
public class AnalyticsJdbcDao {

    private final JdbcTemplate jdbcTemplate;

    public AnalyticsJdbcDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> getAdminDashboardStats() {
        String sql = """
            SELECT
                (SELECT COUNT(*) FROM customers) AS total_customers,
                (SELECT COUNT(*) FROM sellers) AS total_sellers,
                (SELECT COUNT(*) FROM sellers WHERE approval_status = 'PENDING') AS pending_sellers,
                (SELECT COUNT(*) FROM sellers WHERE approval_status = 'APPROVED') AS approved_sellers,
                (SELECT COUNT(*) FROM products WHERE status <> 'DELETED') AS total_products,
                (SELECT COUNT(*) FROM products WHERE status = 'ACTIVE') AS active_products,
                (SELECT COUNT(*) FROM orders) AS total_orders,
                (SELECT COUNT(*) FROM orders WHERE order_status IN ('DELIVERED', 'COMPLETED')) AS completed_orders,
                (SELECT COUNT(*) FROM orders WHERE order_status = 'CANCELLED') AS cancelled_orders,
                (SELECT COUNT(*) FROM orders WHERE payment_status = 'PENDING' AND order_status <> 'CANCELLED') AS pending_payments,
                (SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE order_status <> 'CANCELLED') AS total_sales,
                (SELECT COALESCE(SUM(commission_amount), 0) FROM seller_transactions WHERE status = 'CREDITED') AS platform_revenue,
                (SELECT COALESCE(SUM(net_earning), 0) FROM seller_transactions WHERE status = 'CREDITED') AS seller_earnings,
                (SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE payment_status = 'PAID' AND payment_method = 'COD') AS cod_collections,
                (SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE payment_status = 'PAID' AND payment_method IN ('SIMULATED_ONLINE', 'DEMO_QR')) AS online_collections,
                (SELECT COALESCE(SUM(seller_earning), 0) FROM order_items WHERE seller_credited = 0 AND item_status <> 'CANCELLED') AS pending_seller_payable
            """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalCustomers", rs.getLong("total_customers"));
            stats.put("totalSellers", rs.getLong("total_sellers"));
            stats.put("pendingSellers", rs.getLong("pending_sellers"));
            stats.put("approvedSellers", rs.getLong("approved_sellers"));
            stats.put("totalProducts", rs.getLong("total_products"));
            stats.put("activeProducts", rs.getLong("active_products"));
            stats.put("totalOrders", rs.getLong("total_orders"));
            stats.put("completedOrders", rs.getLong("completed_orders"));
            stats.put("cancelledOrders", rs.getLong("cancelled_orders"));
            stats.put("pendingPayments", rs.getLong("pending_payments"));
            stats.put("totalSales", nonNull(rs.getBigDecimal("total_sales")));
            stats.put("platformRevenue", nonNull(rs.getBigDecimal("platform_revenue")));
            stats.put("sellerEarnings", nonNull(rs.getBigDecimal("seller_earnings")));
            stats.put("codCollections", nonNull(rs.getBigDecimal("cod_collections")));
            stats.put("onlineCollections", nonNull(rs.getBigDecimal("online_collections")));
            stats.put("pendingSellerPayable", nonNull(rs.getBigDecimal("pending_seller_payable")));
            return stats;
        });
    }

    public List<Map<String, Object>> getSellerWiseSalesReport() {
        String sql = """
            SELECT
                s.id AS seller_id,
                s.shop_name,
                u.full_name AS owner_name,
                s.approval_status,
                COUNT(DISTINCT oi.order_id) AS total_orders,
                COALESCE(SUM(CASE WHEN oi.item_status <> 'CANCELLED' THEN oi.quantity ELSE 0 END), 0) AS units_sold,
                COALESCE(SUM(CASE WHEN oi.item_status <> 'CANCELLED' THEN oi.line_total ELSE 0 END), 0) AS total_sales,
                COALESCE(SUM(CASE WHEN oi.seller_credited = 1 THEN oi.commission_amount ELSE 0 END), 0) AS commission_earned,
                COALESCE(SUM(CASE WHEN oi.seller_credited = 1 THEN oi.seller_earning ELSE 0 END), 0) AS credited_earnings,
                COALESCE(SUM(CASE WHEN oi.seller_credited = 0 AND oi.item_status <> 'CANCELLED' THEN oi.seller_earning ELSE 0 END), 0) AS pending_earnings
            FROM sellers s
            JOIN users u ON u.id = s.user_id
            LEFT JOIN order_items oi ON oi.seller_id = s.id
            GROUP BY s.id, s.shop_name, u.full_name, s.approval_status
            ORDER BY total_sales DESC, s.shop_name ASC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("sellerId", rs.getLong("seller_id"));
            row.put("shopName", rs.getString("shop_name"));
            row.put("ownerName", rs.getString("owner_name"));
            row.put("approvalStatus", rs.getString("approval_status"));
            row.put("totalOrders", rs.getLong("total_orders"));
            row.put("unitsSold", rs.getLong("units_sold"));
            row.put("totalSales", nonNull(rs.getBigDecimal("total_sales")));
            row.put("commissionEarned", nonNull(rs.getBigDecimal("commission_earned")));
            row.put("creditedEarnings", nonNull(rs.getBigDecimal("credited_earnings")));
            row.put("pendingEarnings", nonNull(rs.getBigDecimal("pending_earnings")));
            return row;
        });
    }

    public List<Map<String, Object>> getCategorySalesAndStockSummary() {
        String sql = """
            SELECT
                c.id AS category_id,
                c.name AS category_name,
                c.icon,
                COUNT(DISTINCT CASE WHEN p.status = 'ACTIVE' THEN p.id END) AS product_count,
                COALESCE(SUM(CASE WHEN oi.item_status <> 'CANCELLED' THEN oi.quantity ELSE 0 END), 0) AS units_sold,
                COALESCE(SUM(CASE WHEN oi.item_status <> 'CANCELLED' THEN oi.line_total ELSE 0 END), 0) AS revenue
            FROM categories c
            LEFT JOIN products p ON p.category_id = c.id
            LEFT JOIN order_items oi ON oi.product_id = p.id
            GROUP BY c.id, c.name, c.icon
            ORDER BY c.id ASC
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("categoryId", rs.getLong("category_id"));
            row.put("categoryName", rs.getString("category_name"));
            row.put("icon", rs.getString("icon"));
            row.put("productCount", rs.getLong("product_count"));
            row.put("unitsSold", rs.getLong("units_sold"));
            row.put("revenue", nonNull(rs.getBigDecimal("revenue")));
            return row;
        });
    }

    public Map<String, Object> getSellerStats(Long sellerId) {
        String sql = """
            SELECT
                (SELECT COUNT(*) FROM products WHERE seller_id = ? AND status <> 'DELETED') AS total_products,
                (SELECT COUNT(*) FROM products WHERE seller_id = ? AND status = 'ACTIVE') AS active_products,
                (SELECT COUNT(*) FROM products WHERE seller_id = ? AND status = 'ACTIVE' AND stock > 0 AND stock <= low_stock_threshold) AS low_stock,
                (SELECT COUNT(*) FROM products WHERE seller_id = ? AND status = 'ACTIVE' AND stock = 0) AS out_of_stock,
                (SELECT COUNT(DISTINCT order_id) FROM order_items WHERE seller_id = ?) AS total_orders,
                (SELECT COUNT(DISTINCT order_id) FROM order_items WHERE seller_id = ? AND item_status IN ('PLACED', 'CONFIRMED', 'PROCESSING', 'SHIPPED')) AS pending_orders,
                (SELECT COUNT(DISTINCT order_id) FROM order_items WHERE seller_id = ? AND item_status IN ('DELIVERED', 'COMPLETED')) AS completed_orders,
                (SELECT COALESCE(SUM(line_total), 0) FROM order_items WHERE seller_id = ? AND item_status <> 'CANCELLED') AS total_sales,
                (SELECT COALESCE(SUM(net_earning), 0) FROM seller_transactions WHERE seller_id = ? AND status = 'CREDITED') AS credited_earnings,
                (SELECT COALESCE(SUM(commission_amount), 0) FROM seller_transactions WHERE seller_id = ? AND status = 'CREDITED') AS total_commission,
                (SELECT COALESCE(SUM(seller_earning), 0) FROM order_items WHERE seller_id = ? AND seller_credited = 0 AND item_status <> 'CANCELLED') AS pending_earnings
            """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalProducts", rs.getLong("total_products"));
            stats.put("activeProducts", rs.getLong("active_products"));
            stats.put("lowStock", rs.getLong("low_stock"));
            stats.put("outOfStock", rs.getLong("out_of_stock"));
            stats.put("totalOrders", rs.getLong("total_orders"));
            stats.put("pendingOrders", rs.getLong("pending_orders"));
            stats.put("completedOrders", rs.getLong("completed_orders"));
            stats.put("totalSales", nonNull(rs.getBigDecimal("total_sales")));
            stats.put("creditedEarnings", nonNull(rs.getBigDecimal("credited_earnings")));
            stats.put("totalCommission", nonNull(rs.getBigDecimal("total_commission")));
            stats.put("pendingEarnings", nonNull(rs.getBigDecimal("pending_earnings")));
            return stats;
        }, sellerId, sellerId, sellerId, sellerId, sellerId, sellerId, sellerId, sellerId, sellerId, sellerId, sellerId);
    }

    public Map<String, Object> getFinancialOverview() {
        String sql = """
            SELECT
                (SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE order_status <> 'CANCELLED') AS gross_order_value,
                (SELECT COUNT(*) FROM payments WHERE status = 'PAID') AS successful_payments_count,
                (SELECT COALESCE(SUM(amount), 0) FROM payments WHERE status = 'PAID') AS successful_payments_amount,
                (SELECT COUNT(*) FROM payments WHERE status = 'FAILED') AS failed_payments_count,
                (SELECT COUNT(*) FROM payments WHERE status = 'PENDING') AS pending_payments_count,
                (SELECT COALESCE(SUM(amount), 0) FROM payments WHERE status = 'PENDING') AS pending_payments_amount,
                (SELECT COALESCE(SUM(amount), 0) FROM payments WHERE status = 'PAID' AND payment_method = 'COD') AS cod_collected,
                (SELECT COALESCE(SUM(amount), 0) FROM payments WHERE status = 'PAID' AND payment_method IN ('SIMULATED_ONLINE', 'DEMO_QR')) AS simulated_online_collected,
                (SELECT COALESCE(SUM(commission_amount), 0) FROM seller_transactions WHERE status = 'CREDITED') AS platform_commission,
                (SELECT COALESCE(SUM(net_earning), 0) FROM seller_transactions WHERE status = 'CREDITED') AS seller_credited_total,
                (SELECT COALESCE(SUM(seller_earning), 0) FROM order_items WHERE seller_credited = 0 AND item_status <> 'CANCELLED') AS seller_payable_pending
            """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("grossOrderValue", nonNull(rs.getBigDecimal("gross_order_value")));
            map.put("successfulPaymentsCount", rs.getLong("successful_payments_count"));
            map.put("successfulPaymentsAmount", nonNull(rs.getBigDecimal("successful_payments_amount")));
            map.put("failedPaymentsCount", rs.getLong("failed_payments_count"));
            map.put("pendingPaymentsCount", rs.getLong("pending_payments_count"));
            map.put("pendingPaymentsAmount", nonNull(rs.getBigDecimal("pending_payments_amount")));
            map.put("codCollected", nonNull(rs.getBigDecimal("cod_collected")));
            map.put("simulatedOnlineCollected", nonNull(rs.getBigDecimal("simulated_online_collected")));
            map.put("platformCommission", nonNull(rs.getBigDecimal("platform_commission")));
            map.put("sellerCreditedTotal", nonNull(rs.getBigDecimal("seller_credited_total")));
            map.put("sellerPayablePending", nonNull(rs.getBigDecimal("seller_payable_pending")));
            return map;
        });
    }

    public Map<String, Object> getCustomerDashboardStats(Long customerId) {
        String sql = """
            SELECT
                (SELECT COUNT(*) FROM orders WHERE customer_id = ?) AS total_orders,
                (SELECT COUNT(*) FROM orders WHERE customer_id = ? AND order_status IN ('PLACED', 'CONFIRMED', 'PROCESSING', 'SHIPPED')) AS active_orders,
                (SELECT COUNT(*) FROM orders WHERE customer_id = ? AND order_status IN ('DELIVERED', 'COMPLETED')) AS completed_orders,
                (SELECT COUNT(*) FROM orders WHERE customer_id = ? AND order_status = 'CANCELLED') AS cancelled_orders,
                (SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE customer_id = ? AND order_status <> 'CANCELLED') AS total_spent,
                (SELECT COALESCE(SUM(ci.quantity), 0) FROM cart_items ci JOIN carts c ON c.id = ci.cart_id WHERE c.customer_id = ?) AS cart_count,
                (SELECT COUNT(*) FROM addresses WHERE customer_id = ?) AS address_count
            """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalOrders", rs.getLong("total_orders"));
            stats.put("activeOrders", rs.getLong("active_orders"));
            stats.put("completedOrders", rs.getLong("completed_orders"));
            stats.put("cancelledOrders", rs.getLong("cancelled_orders"));
            stats.put("totalSpent", nonNull(rs.getBigDecimal("total_spent")));
            stats.put("cartCount", rs.getLong("cart_count"));
            stats.put("addressCount", rs.getLong("address_count"));
            return stats;
        }, customerId, customerId, customerId, customerId, customerId, customerId, customerId);
    }

    private BigDecimal nonNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
