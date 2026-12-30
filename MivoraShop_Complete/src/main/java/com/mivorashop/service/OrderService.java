package com.mivorashop.service;

import com.mivorashop.dto.Dtos.*;
import com.mivorashop.entity.*;
import com.mivorashop.exception.ApiException;
import com.mivorashop.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class OrderService {

    private static final Set<String> CANCELLABLE_STATUSES = Set.of("PLACED", "CONFIRMED", "PROCESSING");

    @Value("${app.commission.rate:5.00}")
    private BigDecimal commissionRate;

    private final OrderRepository orderRepo;
    private final OrderItemRepository orderItemRepo;
    private final CartRepository cartRepo;
    private final CartItemRepository cartItemRepo;
    private final ProductRepository productRepo;
    private final AddressRepository addressRepo;
    private final PaymentService paymentService;
    private final NotificationService notificationService;

    public OrderService(OrderRepository orderRepo,
                        OrderItemRepository orderItemRepo,
                        CartRepository cartRepo,
                        CartItemRepository cartItemRepo,
                        ProductRepository productRepo,
                        AddressRepository addressRepo,
                        PaymentService paymentService,
                        NotificationService notificationService) {
        this.orderRepo = orderRepo;
        this.orderItemRepo = orderItemRepo;
        this.cartRepo = cartRepo;
        this.cartItemRepo = cartItemRepo;
        this.productRepo = productRepo;
        this.addressRepo = addressRepo;
        this.paymentService = paymentService;
        this.notificationService = notificationService;
    }

    @Transactional
    public OrderView checkout(Customer customer, CheckoutRequest req) {
        // Idempotency protection against duplicate submissions
        if (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()) {
            Optional<Order> existing = orderRepo.findByIdempotencyKey(req.idempotencyKey().trim());
            if (existing.isPresent() && existing.get().getCustomer().getId().equals(customer.getId())) {
                return toView(existing.get());
            }
        }

        String method = req.paymentMethod().trim().toUpperCase();
        if (!Set.of("COD", "SIMULATED_ONLINE", "DEMO_QR").contains(method)) {
            throw ApiException.badRequest("Unsupported payment method. Use COD, SIMULATED_ONLINE, or DEMO_QR.");
        }

        Address address = null;
        String shipName;
        String shipPhone;
        String shipAddr;

        if (req.addressId() != null) {
            address = addressRepo.findById(req.addressId())
                    .orElseThrow(() -> ApiException.notFound("Selected address not found."));
            if (!address.getCustomer().getId().equals(customer.getId())) {
                throw ApiException.forbidden("Selected address does not belong to your account.");
            }
            shipName = address.getRecipientName();
            shipPhone = address.getPhone();
            shipAddr = address.formatted();
        } else {
            if (isBlank(req.shippingName()) || isBlank(req.shippingPhone()) || isBlank(req.shippingAddress())) {
                throw ApiException.badRequest("Please select a saved address or enter recipient name, phone, and delivery address.");
            }
            shipName = req.shippingName().trim();
            shipPhone = req.shippingPhone().trim();
            shipAddr = req.shippingAddress().trim();
        }

        Cart cart = cartRepo.findByCustomerId(customer.getId())
                .orElseThrow(() -> ApiException.badRequest("Your cart is empty."));
        List<CartItem> cartItems = cartItemRepo.findByCartIdOrderByCreatedAtAsc(cart.getId());
        if (cartItems.isEmpty()) {
            throw ApiException.badRequest("Your cart is empty. Add products before checkout.");
        }

        // Verify prices & stock server-side with pessimistic row lock
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<Product> lockedProducts = new ArrayList<>();
        for (CartItem ci : cartItems) {
            Product product = productRepo.findByIdForUpdate(ci.getProduct().getId())
                    .orElseThrow(() -> ApiException.notFound("Product not found: " + ci.getProduct().getName()));
            if (!"ACTIVE".equalsIgnoreCase(product.getStatus())) {
                throw ApiException.badRequest("Product is no longer available: " + product.getName());
            }
            if (product.getStock() == null || product.getStock() < ci.getQuantity()) {
                throw ApiException.badRequest("Insufficient stock for " + product.getName()
                        + ". Available: " + product.getStock());
            }
            totalAmount = totalAmount.add(product.getEffectivePrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
            lockedProducts.add(product);
        }

        Order order = new Order();
        order.setOrderNumber(generateOrderNumber());
        order.setCustomer(customer);
        order.setAddress(address);
        order.setShippingName(shipName);
        order.setShippingPhone(shipPhone);
        order.setShippingAddress(shipAddr);
        order.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        order.setPaymentMethod(method);
        order.setPaymentStatus("PENDING");
        order.setOrderStatus("COD".equals(method) ? "CONFIRMED" : "PLACED");
        order.setIdempotencyKey(isBlank(req.idempotencyKey()) ? null : req.idempotencyKey().trim());
        order.setNotes(isBlank(req.notes()) ? null : req.notes().trim());
        order = orderRepo.save(order);

        Set<Long> notifiedSellerUserIds = new HashSet<>();
        for (int i = 0; i < cartItems.size(); i++) {
            CartItem ci = cartItems.get(i);
            Product p = lockedProducts.get(i);

            BigDecimal unitPrice = p.getEffectivePrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(ci.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal commission = lineTotal.multiply(commissionRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal sellerEarning = lineTotal.subtract(commission).setScale(2, RoundingMode.HALF_UP);

            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProduct(p);
            oi.setSeller(p.getSeller());
            oi.setProductName(p.getName());
            oi.setProductImage(p.getImageUrl());
            oi.setUnitPrice(unitPrice);
            oi.setQuantity(ci.getQuantity());
            oi.setLineTotal(lineTotal);
            oi.setCommissionRate(commissionRate);
            oi.setCommissionAmount(commission);
            oi.setSellerEarning(sellerEarning);
            oi.setItemStatus("COD".equals(method) ? "CONFIRMED" : "PLACED");
            oi.setSellerCredited(false);
            orderItemRepo.save(oi);

            // Decrement inventory atomically
            p.setStock(p.getStock() - ci.getQuantity());
            productRepo.save(p);

            // Notify seller once per order
            User sellerUser = p.getSeller().getUser();
            if (notifiedSellerUserIds.add(sellerUser.getId())) {
                notificationService.notify(sellerUser,
                        "New Order Received — " + order.getOrderNumber(),
                        "Customer " + shipName + " placed an order containing your products (" + method + ").",
                        "ORDER", order.getId());
            }
        }

        // Create initial pending payment record & track pending seller earnings
        paymentService.createInitialPayment(order);
        paymentService.addPendingEarningsForOrder(order);

        // Clear customer cart
        cartItemRepo.deleteByCartId(cart.getId());

        // Notify customer
        String confirmMsg = confirmationMessageFor(order);
        notificationService.notify(customer.getUser(),
                "Order Confirmed — " + order.getOrderNumber(),
                confirmMsg, "ORDER", order.getId());

        return toView(order);
    }

    @Transactional(readOnly = true)
    public List<OrderView> listCustomerOrders(Customer customer) {
        return orderRepo.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public OrderView getCustomerOrder(Customer customer, Long orderId) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.forbidden("You cannot view another customer's order.");
        }
        return toView(order);
    }

    @Transactional
    public OrderView updateOrderShipping(Customer customer, Long orderId, UpdateOrderShippingRequest req) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.forbidden("Access denied.");
        }
        if (!Set.of("PLACED", "CONFIRMED").contains(order.getOrderStatus())) {
            throw ApiException.badRequest("Shipping details can only be updated before the order is processed or shipped.");
        }
        order.setShippingName(req.shippingName().trim());
        order.setShippingPhone(req.shippingPhone().trim());
        order.setShippingAddress(req.shippingAddress().trim());
        if (req.notes() != null) order.setNotes(req.notes().trim());
        return toView(orderRepo.save(order));
    }

    @Transactional
    public OrderView cancelCustomerOrder(Customer customer, Long orderId) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.forbidden("Access denied.");
        }
        if (!CANCELLABLE_STATUSES.contains(order.getOrderStatus())) {
            throw ApiException.badRequest("This order can no longer be cancelled (status: " + order.getOrderStatus() + ").");
        }
        performCancellation(order, "Cancelled by customer");
        return toView(order);
    }

    @Transactional
    public void performCancellation(Order order, String reason) {
        if ("CANCELLED".equalsIgnoreCase(order.getOrderStatus())) {
            return;
        }
        List<OrderItem> items = orderItemRepo.findByOrderId(order.getId());
        for (OrderItem oi : items) {
            if (!"CANCELLED".equalsIgnoreCase(oi.getItemStatus())) {
                Product p = productRepo.findByIdForUpdate(oi.getProduct().getId()).orElse(null);
                if (p != null) {
                    p.setStock(p.getStock() + oi.getQuantity());
                    productRepo.save(p);
                }
                paymentService.releasePendingEarningsForItem(oi);
                oi.setItemStatus("CANCELLED");
                orderItemRepo.save(oi);
            }
        }
        order.setOrderStatus("CANCELLED");
        if ("PAID".equalsIgnoreCase(order.getPaymentStatus())) {
            order.setPaymentStatus("REFUNDED");
        }
        orderRepo.save(order);

        notificationService.notify(order.getCustomer().getUser(),
                "Order Cancelled — " + order.getOrderNumber(),
                reason + ". Any reserved stock has been restored.", "ORDER", order.getId());
    }

    public OrderView toView(Order o) {
        List<OrderItemView> itemViews = orderItemRepo.findByOrderId(o.getId()).stream()
                .map(this::toItemView).toList();
        List<PaymentView> paymentViews = paymentService.listForOrder(o.getId());
        return new OrderView(
                o.getId(), o.getOrderNumber(),
                o.getCustomer().getId(),
                o.getCustomer().getUser().getFullName(),
                o.getCustomer().getUser().getEmail(),
                o.getShippingName(), o.getShippingPhone(), o.getShippingAddress(),
                o.getTotalAmount(), o.getPaymentMethod(), o.getPaymentStatus(),
                o.getOrderStatus(), o.getNotes(), confirmationMessageFor(o),
                o.getCreatedAt(), itemViews, paymentViews
        );
    }

    public OrderItemView toItemView(OrderItem oi) {
        Order o = oi.getOrder();
        return new OrderItemView(
                oi.getId(), o.getId(), o.getOrderNumber(),
                oi.getProduct().getId(), oi.getProductName(), oi.getProductImage(),
                oi.getSeller().getId(), oi.getSeller().getShopName(),
                oi.getUnitPrice(), oi.getQuantity(), oi.getLineTotal(),
                oi.getCommissionRate(), oi.getCommissionAmount(), oi.getSellerEarning(),
                oi.getItemStatus(), oi.getSellerCredited(),
                o.getPaymentMethod(), o.getPaymentStatus(),
                o.getShippingName(), o.getShippingPhone(), o.getShippingAddress(),
                o.getCreatedAt()
        );
    }

    private String confirmationMessageFor(Order order) {
        if ("CANCELLED".equalsIgnoreCase(order.getOrderStatus())) {
            return "This order has been cancelled.";
        }
        if ("COD".equalsIgnoreCase(order.getPaymentMethod()) && "PENDING".equalsIgnoreCase(order.getPaymentStatus())) {
            return "Your order has been confirmed. Pay on delivery.";
        }
        if ("PAID".equalsIgnoreCase(order.getPaymentStatus())) {
            return "COD".equalsIgnoreCase(order.getPaymentMethod())
                    ? "Your order is complete and Cash on Delivery payment has been collected."
                    : "Payment confirmed (simulated demo payment — no real money charged). Your order is confirmed!";
        }
        if ("FAILED".equalsIgnoreCase(order.getPaymentStatus())) {
            return "Simulated payment failed. Please retry payment to confirm your order.";
        }
        return "Order placed! Complete the simulated payment to confirm your order.";
    }

    private String generateOrderNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "MIV-" + datePart + "-" + rand;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
