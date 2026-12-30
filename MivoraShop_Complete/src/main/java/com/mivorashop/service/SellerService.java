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
public class SellerService {

    private static final List<String> ALLOWED_ITEM_STATUSES =
            List.of("CONFIRMED", "PROCESSING", "SHIPPED", "DELIVERED", "COMPLETED");

    private final ProductRepository productRepo;
    private final ProductImageRepository productImageRepo;
    private final CategoryRepository categoryRepo;
    private final OrderRepository orderRepo;
    private final OrderItemRepository orderItemRepo;
    private final SellerTransactionRepository sellerTxRepo;
    private final AnalyticsJdbcDao analyticsDao;
    private final CatalogService catalogService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final NotificationService notificationService;

    public SellerService(ProductRepository productRepo,
                         ProductImageRepository productImageRepo,
                         CategoryRepository categoryRepo,
                         OrderRepository orderRepo,
                         OrderItemRepository orderItemRepo,
                         SellerTransactionRepository sellerTxRepo,
                         AnalyticsJdbcDao analyticsDao,
                         CatalogService catalogService,
                         OrderService orderService,
                         PaymentService paymentService,
                         NotificationService notificationService) {
        this.productRepo = productRepo;
        this.productImageRepo = productImageRepo;
        this.categoryRepo = categoryRepo;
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
    public Map<String, Object> getDashboard(Seller seller) {
        Map<String, Object> stats = new LinkedHashMap<>(analyticsDao.getSellerStats(seller.getId()));
        Map<String, Object> shop = new LinkedHashMap<>();
        shop.put("id", seller.getId());
        shop.put("shopName", seller.getShopName());
        shop.put("ownerName", seller.getUser().getFullName());
        shop.put("email", seller.getUser().getEmail());
        shop.put("phone", seller.getUser().getPhone());
        shop.put("shopAddress", seller.getShopAddress());
        shop.put("approvalStatus", seller.getApprovalStatus());
        shop.put("totalCreditedEarnings", seller.getTotalCreditedEarnings());
        shop.put("totalPendingEarnings", seller.getTotalPendingEarnings());
        stats.put("shop", shop);
        return stats;
    }

    @Transactional(readOnly = true)
    public List<ProductView> listProducts(Seller seller, String q, Long categoryId, String availability) {
        List<Product> list = productRepo.findBySellerIdAndStatusNotOrderByCreatedAtDesc(seller.getId(), "DELETED");
        if (q != null && !q.isBlank()) {
            String kw = q.trim().toLowerCase();
            list = list.stream().filter(p ->
                    (p.getName() != null && p.getName().toLowerCase().contains(kw))
                    || (p.getSku() != null && p.getSku().toLowerCase().contains(kw))
                    || (p.getBrand() != null && p.getBrand().toLowerCase().contains(kw))
                    || (p.getDescription() != null && p.getDescription().toLowerCase().contains(kw))
            ).toList();
        }
        if (categoryId != null) {
            list = list.stream().filter(p -> p.getCategory() != null && p.getCategory().getId().equals(categoryId)).toList();
        }
        if (availability != null && !availability.isBlank()) {
            switch (availability.trim().toUpperCase()) {
                case "IN_STOCK" -> list = list.stream().filter(p -> p.getStock() != null && p.getStock() > p.getLowStockThreshold()).toList();
                case "LOW_STOCK" -> list = list.stream().filter(p -> p.getStock() != null && p.getStock() > 0 && p.getStock() <= p.getLowStockThreshold()).toList();
                case "OUT_OF_STOCK" -> list = list.stream().filter(p -> p.getStock() == null || p.getStock() == 0).toList();
                case "INACTIVE" -> list = list.stream().filter(p -> "INACTIVE".equalsIgnoreCase(p.getStatus())).toList();
                default -> {}
            }
        }
        return list.stream().map(catalogService::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductView> listProducts(Seller seller) {
        return listProducts(seller, null, null, null);
    }

    @Transactional(readOnly = true)
    public ProductView getProduct(Seller seller, Long productId) {
        Product p = requireOwnedProduct(seller, productId);
        return catalogService.toView(p);
    }

    @Transactional
    public ProductView createProduct(Seller seller, ProductRequest req) {
        Category category = categoryRepo.findById(req.categoryId())
                .orElseThrow(() -> ApiException.notFound("Category not found."));

        Product p = new Product();
        p.setSeller(seller);
        p.setCategory(category);
        applyProduct(p, req, true);
        p = productRepo.save(p);
        syncImages(p, req);
        return catalogService.toView(p);
    }

    @Transactional
    public ProductView updateProduct(Seller seller, Long productId, ProductRequest req) {
        Product p = requireOwnedProduct(seller, productId);
        Category category = categoryRepo.findById(req.categoryId())
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        p.setCategory(category);
        applyProduct(p, req, false);
        p = productRepo.save(p);
        syncImages(p, req);
        return catalogService.toView(p);
    }

    @Transactional
    public void deleteProduct(Seller seller, Long productId) {
        Product p = requireOwnedProduct(seller, productId);
        if (orderItemRepo.countByProductId(p.getId()) > 0) {
            // Preserve order history integrity using soft delete
            p.setStatus("DELETED");
            productRepo.save(p);
        } else {
            productRepo.delete(p);
        }
    }

    @Transactional
    public ProductView toggleProductStatus(Seller seller, Long productId, String status) {
        Product p = requireOwnedProduct(seller, productId);
        String next = status.trim().toUpperCase();
        if (!Set.of("ACTIVE", "INACTIVE").contains(next)) {
            throw ApiException.badRequest("Status must be ACTIVE or INACTIVE.");
        }
        p.setStatus(next);
        return catalogService.toView(productRepo.save(p));
    }

    @Transactional(readOnly = true)
    public List<OrderItemView> listOrders(Seller seller) {
        return orderItemRepo.findBySellerIdOrderByOrderCreatedAtDesc(seller.getId())
                .stream().map(orderService::toItemView).toList();
    }

    @Transactional
    public OrderItemView updateOrderItemStatus(Seller seller, Long orderItemId, StatusUpdateRequest req) {
        OrderItem item = orderItemRepo.findById(orderItemId)
                .orElseThrow(() -> ApiException.notFound("Order item not found."));
        if (!item.getSeller().getId().equals(seller.getId())) {
            throw ApiException.forbidden("You cannot update another seller's order item.");
        }
        if ("CANCELLED".equalsIgnoreCase(item.getItemStatus())) {
            throw ApiException.badRequest("Cannot update a cancelled order item.");
        }

        String next = req.status().trim().toUpperCase();
        if (!ALLOWED_ITEM_STATUSES.contains(next)) {
            throw ApiException.badRequest("Invalid status. Allowed: " + ALLOWED_ITEM_STATUSES);
        }

        item.setItemStatus(next);
        orderItemRepo.save(item);

        // Sync parent order status based on all items in the order
        Order order = item.getOrder();
        List<OrderItem> allItems = orderItemRepo.findByOrderId(order.getId());
        boolean allDeliveredOrDone = allItems.stream()
                .filter(i -> !"CANCELLED".equalsIgnoreCase(i.getItemStatus()))
                .allMatch(i -> Set.of("DELIVERED", "COMPLETED").contains(i.getItemStatus()));
        boolean anyShipped = allItems.stream().anyMatch(i -> "SHIPPED".equalsIgnoreCase(i.getItemStatus()));
        boolean anyProcessing = allItems.stream().anyMatch(i -> "PROCESSING".equalsIgnoreCase(i.getItemStatus()));

        if (allDeliveredOrDone) {
            boolean allCompleted = allItems.stream()
                    .filter(i -> !"CANCELLED".equalsIgnoreCase(i.getItemStatus()))
                    .allMatch(i -> "COMPLETED".equalsIgnoreCase(i.getItemStatus()));
            order.setOrderStatus(allCompleted ? "COMPLETED" : "DELIVERED");
        } else if (anyShipped) {
            order.setOrderStatus("SHIPPED");
        } else if (anyProcessing) {
            order.setOrderStatus("PROCESSING");
        } else if ("CONFIRMED".equals(next)) {
            order.setOrderStatus("CONFIRMED");
        }
        orderRepo.save(order);

        // Automatically collect COD payment when delivered/completed if requested or completed
        if ("COMPLETED".equals(next) && "COD".equalsIgnoreCase(order.getPaymentMethod())
                && !"PAID".equalsIgnoreCase(order.getPaymentStatus())) {
            paymentService.markCodCollected(order);
        }

        notificationService.notify(order.getCustomer().getUser(),
                "Order Update — " + order.getOrderNumber(),
                item.getProductName() + " is now " + next + ".",
                "ORDER", order.getId());

        return orderService.toItemView(item);
    }

    @Transactional
    public OrderItemView collectCodPayment(Seller seller, Long orderItemId) {
        OrderItem item = orderItemRepo.findById(orderItemId)
                .orElseThrow(() -> ApiException.notFound("Order item not found."));
        if (!item.getSeller().getId().equals(seller.getId())) {
            throw ApiException.forbidden("Access denied.");
        }
        Order order = item.getOrder();
        if (!"COD".equalsIgnoreCase(order.getPaymentMethod())) {
            throw ApiException.badRequest("Only Cash on Delivery orders can be marked as collected.");
        }
        if (!Set.of("DELIVERED", "COMPLETED").contains(item.getItemStatus())) {
            item.setItemStatus("COMPLETED");
            orderItemRepo.save(item);
            order.setOrderStatus("COMPLETED");
            orderRepo.save(order);
        }
        paymentService.markCodCollected(order);
        return orderService.toItemView(orderItemRepo.findById(orderItemId).orElseThrow());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getEarningsSummary(Seller seller) {
        Map<String, Object> stats = new LinkedHashMap<>(analyticsDao.getSellerStats(seller.getId()));
        List<SellerTransactionView> txViews = listTransactions(seller);
        List<OrderItemView> pendingItems = orderItemRepo.findBySellerIdOrderByOrderCreatedAtDesc(seller.getId())
                .stream()
                .filter(i -> !Boolean.TRUE.equals(i.getSellerCredited()) && !"CANCELLED".equalsIgnoreCase(i.getItemStatus()))
                .map(orderService::toItemView).toList();
        stats.put("commissionRate", 5.0);
        stats.put("transactions", txViews);
        stats.put("pendingItems", pendingItems);
        return stats;
    }

    @Transactional(readOnly = true)
    public List<SellerTransactionView> listTransactions(Seller seller) {
        return sellerTxRepo.findBySellerIdOrderByCreatedAtDesc(seller.getId()).stream()
                .map(tx -> new SellerTransactionView(
                        tx.getId(), tx.getTransactionReference(),
                        tx.getOrder().getId(), tx.getOrder().getOrderNumber(),
                        tx.getOrderItem().getId(),
                        tx.getOrderItem().getProductName(),
                        tx.getOrderItem().getQuantity(),
                        tx.getGrossAmount(), tx.getCommissionRate(),
                        tx.getCommissionAmount(), tx.getNetEarning(),
                        tx.getStatus(), tx.getDescription(), tx.getCreatedAt()
                )).toList();
    }

    private Product requireOwnedProduct(Seller seller, Long productId) {
        Product p = productRepo.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        if ("DELETED".equalsIgnoreCase(p.getStatus())) {
            throw ApiException.notFound("Product not found.");
        }
        if (!p.getSeller().getId().equals(seller.getId())) {
            throw ApiException.forbidden("You do not have permission to access or modify this product.");
        }
        return p;
    }

    private void applyProduct(Product p, ProductRequest req, boolean isNew) {
        if (req.discountedPrice() != null && req.discountedPrice().compareTo(req.price()) >= 0) {
            throw ApiException.badRequest("Discounted price must be lower than the regular price.");
        }
        p.setName(req.name().trim());
        p.setBrand(req.brand() != null ? req.brand().trim() : null);
        p.setDescription(req.description().trim());
        p.setPrice(req.price());
        p.setDiscountedPrice(req.discountedPrice());
        p.setOriginalPrice(req.originalPrice());
        p.setStock(req.stock());
        p.setLowStockThreshold(req.lowStockThreshold() != null ? req.lowStockThreshold() : 5);
        p.setSizes(req.sizes() != null ? req.sizes().trim() : null);
        p.setColors(req.colors() != null ? req.colors().trim() : null);

        String primary = req.imageUrl() != null ? req.imageUrl().trim() : "";
        if (primary.isEmpty() && req.images() != null) {
            primary = req.images().stream().filter(u -> u != null && !u.isBlank()).map(String::trim).findFirst().orElse("");
        }
        if (!primary.isEmpty()) {
            p.setImageUrl(primary);
        } else if (isNew && (p.getImageUrl() == null || p.getImageUrl().isBlank())) {
            p.setImageUrl("/images/products/default-product.svg");
        }
        if (req.sku() != null && !req.sku().isBlank()) {
            String cleanSku = req.sku().trim().toUpperCase();
            if ((isNew || !cleanSku.equalsIgnoreCase(p.getSku())) && productRepo.existsBySku(cleanSku)) {
                throw ApiException.conflict("SKU already exists: " + cleanSku);
            }
            p.setSku(cleanSku);
        } else if (isNew) {
            p.setSku("MIV-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
        }
        if (req.status() != null && Set.of("ACTIVE", "INACTIVE").contains(req.status().toUpperCase())) {
            p.setStatus(req.status().toUpperCase());
        } else if (isNew) {
            p.setStatus("ACTIVE");
        }
    }

    private void syncImages(Product p, ProductRequest req) {
        if (req.images() == null) return;
        List<String> clean = req.images().stream()
                .filter(u -> u != null && !u.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
        productImageRepo.deleteByProductId(p.getId());
        if (!clean.isEmpty()) {
            int order = 0;
            for (String url : clean) {
                productImageRepo.save(new ProductImage(p, url, order++));
            }
            p.setImageUrl(clean.get(0));
            productRepo.save(p);
        } else if (p.getImageUrl() != null && !p.getImageUrl().isBlank()) {
            productImageRepo.save(new ProductImage(p, p.getImageUrl(), 0));
        }
    }
}
