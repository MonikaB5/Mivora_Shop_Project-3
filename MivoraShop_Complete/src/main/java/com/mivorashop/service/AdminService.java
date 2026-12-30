package com.mivorashop.service;

import com.mivorashop.dao.AnalyticsJdbcDao;
import com.mivorashop.dto.Dtos.*;
import com.mivorashop.entity.*;
import com.mivorashop.exception.ApiException;
import com.mivorashop.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AdminService {

    private final UserRepository userRepo;
    private final CustomerRepository customerRepo;
    private final SellerRepository sellerRepo;
    private final CategoryRepository categoryRepo;
    private final ProductRepository productRepo;
    private final OrderRepository orderRepo;
    private final OrderItemRepository orderItemRepo;
    private final SellerTransactionRepository sellerTxRepo;
    private final AnalyticsJdbcDao analyticsDao;
    private final CatalogService catalogService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final NotificationService notificationService;

    public AdminService(UserRepository userRepo,
                        CustomerRepository customerRepo,
                        SellerRepository sellerRepo,
                        CategoryRepository categoryRepo,
                        ProductRepository productRepo,
                        OrderRepository orderRepo,
                        OrderItemRepository orderItemRepo,
                        SellerTransactionRepository sellerTxRepo,
                        AnalyticsJdbcDao analyticsDao,
                        CatalogService catalogService,
                        OrderService orderService,
                        PaymentService paymentService,
                        NotificationService notificationService) {
        this.userRepo = userRepo;
        this.customerRepo = customerRepo;
        this.sellerRepo = sellerRepo;
        this.categoryRepo = categoryRepo;
        this.productRepo = productRepo;
        this.orderRepo = orderRepo;
        this.orderItemRepo = orderItemRepo;
        this.sellerTxRepo = sellerTxRepo;
        this.analyticsDao = analyticsDao;
        this.catalogService = catalogService;
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboard() {
        Map<String, Object> stats = new LinkedHashMap<>(analyticsDao.getAdminDashboardStats());
        stats.put("categorySummary", analyticsDao.getCategorySalesAndStockSummary());
        stats.put("sellerReport", analyticsDao.getSellerWiseSalesReport());
        return stats;
    }

    // ================= CUSTOMERS =================
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listCustomers() {
        return customerRepo.findAllByOrderByCreatedAtDesc().stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            User u = c.getUser();
            m.put("id", c.getId());
            m.put("userId", u.getId());
            m.put("fullName", u.getFullName());
            m.put("email", u.getEmail());
            m.put("phone", u.getPhone());
            m.put("defaultAddress", c.getDefaultAddress());
            m.put("status", u.getStatus());
            m.put("totalOrders", orderRepo.countByCustomerId(c.getId()));
            m.put("createdAt", c.getCreatedAt());
            return m;
        }).toList();
    }

    @Transactional
    public Map<String, Object> updateCustomer(Long customerId, CustomerAdminUpdateRequest req) {
        Customer c = customerRepo.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("Customer not found."));
        User u = c.getUser();
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone() != null ? req.phone().trim() : null);
        if (req.status() != null && Set.of("ACTIVE", "DEACTIVATED").contains(req.status().toUpperCase())) {
            u.setStatus(req.status().toUpperCase());
        }
        userRepo.save(u);
        if (req.defaultAddress() != null) {
            c.setDefaultAddress(req.defaultAddress().trim());
            customerRepo.save(c);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", c.getId());
        res.put("fullName", u.getFullName());
        res.put("email", u.getEmail());
        res.put("status", u.getStatus());
        return res;
    }

    @Transactional
    public void toggleCustomerStatus(Long customerId, String status) {
        Customer c = customerRepo.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("Customer not found."));
        String next = status.trim().toUpperCase();
        if (!Set.of("ACTIVE", "DEACTIVATED").contains(next)) {
            throw ApiException.badRequest("Status must be ACTIVE or DEACTIVATED.");
        }
        User u = c.getUser();
        u.setStatus(next);
        userRepo.save(u);
    }

    // ================= SELLERS =================
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listSellers() {
        List<Map<String, Object>> report = analyticsDao.getSellerWiseSalesReport();
        Map<Long, Map<String, Object>> reportMap = new HashMap<>();
        for (Map<String, Object> r : report) {
            reportMap.put((Long) r.get("sellerId"), r);
        }
        return sellerRepo.findAllByOrderByCreatedAtDesc().stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            Map<String, Object> rep = reportMap.getOrDefault(s.getId(), Map.of());
            m.put("id", s.getId());
            m.put("userId", s.getUser().getId());
            m.put("ownerName", s.getUser().getFullName());
            m.put("email", s.getUser().getEmail());
            m.put("phone", s.getUser().getPhone());
            m.put("shopName", s.getShopName());
            m.put("shopAddress", s.getShopAddress());
            m.put("businessDetails", s.getBusinessDetails());
            m.put("businessDocument", s.getBusinessDocument());
            m.put("approvalStatus", s.getApprovalStatus());
            m.put("userStatus", s.getUser().getStatus());
            m.put("productCount", productRepo.countBySellerIdAndStatusNot(s.getId(), "DELETED"));
            m.put("totalOrders", rep.getOrDefault("totalOrders", 0L));
            m.put("totalSales", rep.getOrDefault("totalSales", 0));
            m.put("creditedEarnings", s.getTotalCreditedEarnings());
            m.put("pendingEarnings", s.getTotalPendingEarnings());
            m.put("createdAt", s.getCreatedAt());
            return m;
        }).toList();
    }

    @Transactional
    public void updateSellerApproval(Long sellerId, String approvalStatus) {
        Seller s = sellerRepo.findById(sellerId)
                .orElseThrow(() -> ApiException.notFound("Seller not found."));
        String next = approvalStatus.trim().toUpperCase();
        if (!Set.of("APPROVED", "REJECTED", "PENDING").contains(next)) {
            throw ApiException.badRequest("Invalid status. Use APPROVED, REJECTED, or PENDING.");
        }
        s.setApprovalStatus(next);
        sellerRepo.save(s);

        User u = s.getUser();
        u.setStatus("APPROVED".equals(next) ? "APPROVED" : ("REJECTED".equals(next) ? "REJECTED" : "PENDING"));
        userRepo.save(u);

        notificationService.notify(u,
                "Seller Account " + next,
                "Your seller application for " + s.getShopName() + " has been " + next.toLowerCase() + " by admin.",
                "SELLER", s.getId());
    }

    @Transactional(readOnly = true)
    public List<ProductView> listSellerProducts(Long sellerId) {
        return productRepo.findBySellerIdAndStatusNotOrderByCreatedAtDesc(sellerId, "DELETED")
                .stream().map(catalogService::toView).toList();
    }

    // ================= CATEGORIES & PRODUCTS =================
    @Transactional(readOnly = true)
    public List<Category> listAllCategories() {
        return categoryRepo.findAllByOrderByNameAsc();
    }

    @Transactional
    public Category createCategory(CategoryRequest req) {
        if (categoryRepo.existsByNameIgnoreCase(req.name().trim())) {
            throw ApiException.conflict("Category already exists: " + req.name());
        }
        Category c = new Category(req.name().trim(), req.description(), req.icon(),
                req.parentCategory() != null && !req.parentCategory().isBlank() ? req.parentCategory().trim() : "Kitchen & Living");
        if (req.active() != null) c.setActive(req.active());
        return categoryRepo.save(c);
    }

    @Transactional(readOnly = true)
    public List<ProductView> listAllProducts() {
        return productRepo.findByStatusNotOrderByCreatedAtDesc("DELETED")
                .stream().map(catalogService::toView).toList();
    }

    @Transactional
    public ProductView updateProduct(Long productId, ProductRequest req) {
        Product p = productRepo.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        Category c = categoryRepo.findById(req.categoryId())
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        p.setCategory(c);
        p.setName(req.name().trim());
        p.setBrand(req.brand() != null ? req.brand().trim() : null);
        p.setDescription(req.description().trim());
        p.setPrice(req.price());
        p.setDiscountedPrice(req.discountedPrice());
        p.setOriginalPrice(req.originalPrice());
        p.setStock(req.stock());
        p.setSizes(req.sizes());
        p.setColors(req.colors());
        if (req.lowStockThreshold() != null) p.setLowStockThreshold(req.lowStockThreshold());
        if (req.imageUrl() != null && !req.imageUrl().isBlank()) p.setImageUrl(req.imageUrl().trim());
        if (req.status() != null && Set.of("ACTIVE", "INACTIVE").contains(req.status().toUpperCase())) {
            p.setStatus(req.status().toUpperCase());
        }
        return catalogService.toView(productRepo.save(p));
    }

    @Transactional
    public void deleteProduct(Long productId) {
        Product p = productRepo.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        if (orderItemRepo.countByProductId(productId) > 0) {
            p.setStatus("DELETED");
            productRepo.save(p);
        } else {
            productRepo.delete(p);
        }
    }

    // ================= ORDERS =================
    @Transactional(readOnly = true)
    public List<OrderView> listAllOrders() {
        return orderRepo.findAllByOrderByCreatedAtDesc().stream()
                .map(orderService::toView).toList();
    }

    @Transactional
    public OrderView cancelOrder(Long orderId, String reason) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
        if ("CANCELLED".equalsIgnoreCase(order.getOrderStatus())) {
            throw ApiException.badRequest("Order is already cancelled.");
        }
        if ("COMPLETED".equalsIgnoreCase(order.getOrderStatus())) {
            throw ApiException.badRequest("Completed orders cannot be cancelled.");
        }
        orderService.performCancellation(order, reason != null && !reason.isBlank() ? reason : "Cancelled by admin");
        return orderService.toView(order);
    }

    @Transactional
    public OrderView markCodPaid(Long orderId) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
        paymentService.markCodCollected(order);
        order.setOrderStatus("COMPLETED");
        orderRepo.save(order);
        return orderService.toView(order);
    }

    // ================= FINANCIAL REPORTS =================
    @Transactional(readOnly = true)
    public Map<String, Object> getFinancialReports() {
        Map<String, Object> report = new LinkedHashMap<>(analyticsDao.getFinancialOverview());
        report.put("sellerBreakdown", analyticsDao.getSellerWiseSalesReport());
        report.put("categoryBreakdown", analyticsDao.getCategorySalesAndStockSummary());
        List<SellerTransactionView> recentTx = sellerTxRepo.findAllByOrderByCreatedAtDesc().stream()
                .limit(50)
                .map(tx -> new SellerTransactionView(
                        tx.getId(), tx.getTransactionReference(),
                        tx.getOrder().getId(), tx.getOrder().getOrderNumber(),
                        tx.getOrderItem().getId(), tx.getOrderItem().getProductName(),
                        tx.getOrderItem().getQuantity(),
                        tx.getGrossAmount(), tx.getCommissionRate(),
                        tx.getCommissionAmount(), tx.getNetEarning(),
                        tx.getStatus(), tx.getDescription(), tx.getCreatedAt()
                )).toList();
        report.put("recentTransactions", recentTx);
        return report;
    }
}
