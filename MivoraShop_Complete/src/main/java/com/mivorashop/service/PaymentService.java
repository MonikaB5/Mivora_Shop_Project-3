package com.mivorashop.service;

import com.mivorashop.dto.Dtos.PaymentView;
import com.mivorashop.dto.Dtos.SimulatePaymentRequest;
import com.mivorashop.entity.*;
import com.mivorashop.exception.ApiException;
import com.mivorashop.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepo;
    private final OrderRepository orderRepo;
    private final OrderItemRepository orderItemRepo;
    private final SellerRepository sellerRepo;
    private final SellerTransactionRepository sellerTxRepo;
    private final NotificationService notificationService;

    public PaymentService(PaymentRepository paymentRepo,
                          OrderRepository orderRepo,
                          OrderItemRepository orderItemRepo,
                          SellerRepository sellerRepo,
                          SellerTransactionRepository sellerTxRepo,
                          NotificationService notificationService) {
        this.paymentRepo = paymentRepo;
        this.orderRepo = orderRepo;
        this.orderItemRepo = orderItemRepo;
        this.sellerRepo = sellerRepo;
        this.sellerTxRepo = sellerTxRepo;
        this.notificationService = notificationService;
    }

    @Transactional
    public Payment createInitialPayment(Order order) {
        Payment p = new Payment();
        p.setOrder(order);
        p.setPaymentReference(generateRef("PAY"));
        p.setPaymentMethod(order.getPaymentMethod());
        p.setAmount(order.getTotalAmount());
        p.setStatus("PENDING");
        p.setSimulated(!"COD".equalsIgnoreCase(order.getPaymentMethod()));
        p.setGatewayNote("COD".equalsIgnoreCase(order.getPaymentMethod())
                ? "Cash on Delivery — collect payment upon delivery."
                : "Awaiting simulated online payment confirmation (demo mode, no real money charged).");
        return paymentRepo.save(p);
    }

    /**
     * Simulates an online or Demo QR payment for a customer's order.
     * NEVER charges real money.
     */
    @Transactional
    public PaymentView simulateOnlinePayment(Customer customer, Long orderId, SimulatePaymentRequest req) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.forbidden("You cannot pay for another customer's order.");
        }
        if ("CANCELLED".equalsIgnoreCase(order.getOrderStatus())) {
            throw ApiException.badRequest("Cannot pay for a cancelled order.");
        }
        if ("PAID".equalsIgnoreCase(order.getPaymentStatus())) {
            throw ApiException.badRequest("This order has already been paid.");
        }
        if ("COD".equalsIgnoreCase(order.getPaymentMethod())) {
            throw ApiException.badRequest("This order uses Cash on Delivery and cannot be paid via online simulation.");
        }

        String outcome = req.outcome().trim().toUpperCase();
        if (!"SUCCESS".equals(outcome) && !"FAILED".equals(outcome)) {
            throw ApiException.badRequest("Outcome must be SUCCESS or FAILED.");
        }

        String method = req.method() != null && !req.method().isBlank()
                ? req.method().trim().toUpperCase()
                : order.getPaymentMethod();
        if (!"SIMULATED_ONLINE".equals(method) && !"DEMO_QR".equals(method)) {
            method = order.getPaymentMethod();
        }

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setPaymentReference(generateRef("SIM"));
        payment.setPaymentMethod(method);
        payment.setAmount(order.getTotalAmount());
        payment.setSimulated(true);

        if ("SUCCESS".equals(outcome)) {
            payment.setStatus("PAID");
            payment.setPaidAt(LocalDateTime.now());
            payment.setGatewayNote("SIMULATION ONLY — Demo payment approved. No real money was transferred. "
                    + (req.gatewayNote() != null ? req.gatewayNote() : ""));
            payment = paymentRepo.save(payment);

            order.setPaymentMethod(method);
            order.setPaymentStatus("PAID");
            if ("PLACED".equalsIgnoreCase(order.getOrderStatus())) {
                order.setOrderStatus("CONFIRMED");
            }
            orderRepo.save(order);

            // Credit sellers inside the same DB transaction
            creditSellersForOrder(order, "Simulated online payment received for " + order.getOrderNumber());

            notificationService.notify(order.getCustomer().getUser(),
                    "Payment Successful (Simulated)",
                    "Simulated payment of ₹" + order.getTotalAmount() + " succeeded for order "
                            + order.getOrderNumber() + ". No real money was charged.",
                    "PAYMENT", order.getId());
        } else {
            payment.setStatus("FAILED");
            payment.setGatewayNote("SIMULATION ONLY — Demo payment declined by user simulation. You may retry or cancel.");
            payment = paymentRepo.save(payment);

            order.setPaymentStatus("FAILED");
            orderRepo.save(order);

            notificationService.notify(order.getCustomer().getUser(),
                    "Payment Failed (Simulated)",
                    "Simulated payment attempt failed for order " + order.getOrderNumber()
                            + ". Please retry payment.",
                    "PAYMENT", order.getId());
        }

        return toView(payment);
    }

    /**
     * Marks a Cash on Delivery order as PAID upon delivery & collection,
     * and credits each eligible seller transactionally.
     */
    @Transactional
    public void markCodCollected(Order order) {
        if (!"COD".equalsIgnoreCase(order.getPaymentMethod())) {
            throw ApiException.badRequest("Order is not a Cash on Delivery order.");
        }
        if ("CANCELLED".equalsIgnoreCase(order.getOrderStatus())) {
            throw ApiException.badRequest("Cannot collect payment for a cancelled order.");
        }
        if ("PAID".equalsIgnoreCase(order.getPaymentStatus())) {
            return; // Idempotent safeguard
        }

        Payment payment = paymentRepo.findTopByOrderIdOrderByCreatedAtDesc(order.getId())
                .orElseGet(() -> createInitialPayment(order));
        payment.setStatus("PAID");
        payment.setPaidAt(LocalDateTime.now());
        payment.setSimulated(false);
        payment.setGatewayNote("Cash on Delivery payment collected upon delivery.");
        paymentRepo.save(payment);

        order.setPaymentStatus("PAID");
        orderRepo.save(order);

        creditSellersForOrder(order, "COD payment collected for " + order.getOrderNumber());

        notificationService.notify(order.getCustomer().getUser(),
                "COD Payment Received",
                "Thank you! Payment of ₹" + order.getTotalAmount() + " for order "
                        + order.getOrderNumber() + " has been recorded as PAID.",
                "PAYMENT", order.getId());
    }

    /**
     * Credits every non-cancelled, uncredited OrderItem's seller atomically.
     * Uses pessimistic seller lock + UNIQUE(order_item_id) constraint to prevent duplicate credits.
     */
    @Transactional
    public void creditSellersForOrder(Order order, String reason) {
        List<OrderItem> items = orderItemRepo.findByOrderId(order.getId());
        for (OrderItem item : items) {
            if ("CANCELLED".equalsIgnoreCase(item.getItemStatus())) continue;
            if (Boolean.TRUE.equals(item.getSellerCredited())) continue;
            if (sellerTxRepo.existsByOrderItemId(item.getId())) {
                item.setSellerCredited(true);
                orderItemRepo.save(item);
                continue;
            }

            Seller seller = sellerRepo.findByIdForUpdate(item.getSeller().getId())
                    .orElseThrow(() -> ApiException.notFound("Seller not found."));

            SellerTransaction tx = new SellerTransaction();
            tx.setSeller(seller);
            tx.setOrder(order);
            tx.setOrderItem(item);
            tx.setTransactionReference(generateRef("TXN"));
            tx.setGrossAmount(item.getLineTotal());
            tx.setCommissionRate(item.getCommissionRate());
            tx.setCommissionAmount(item.getCommissionAmount());
            tx.setNetEarning(item.getSellerEarning());
            tx.setStatus("CREDITED");
            tx.setDescription(reason + " (" + item.getProductName() + " x" + item.getQuantity() + ")");
            sellerTxRepo.save(tx);

            BigDecimal newCredited = seller.getTotalCreditedEarnings().add(item.getSellerEarning());
            BigDecimal newPending = seller.getTotalPendingEarnings().subtract(item.getSellerEarning());
            if (newPending.compareTo(BigDecimal.ZERO) < 0) newPending = BigDecimal.ZERO;

            seller.setTotalCreditedEarnings(newCredited);
            seller.setTotalPendingEarnings(newPending);
            sellerRepo.save(seller);

            item.setSellerCredited(true);
            orderItemRepo.save(item);

            notificationService.notify(seller.getUser(),
                    "Amount Credited — ₹" + item.getSellerEarning(),
                    "₹" + item.getSellerEarning() + " has been credited for order " + order.getOrderNumber()
                            + " (" + item.getProductName() + " x" + item.getQuantity()
                            + "). Platform commission (5%): ₹" + item.getCommissionAmount() + ".",
                    "EARNING", tx.getId());
        }
    }

    @Transactional
    public void addPendingEarningsForOrder(Order order) {
        List<OrderItem> items = orderItemRepo.findByOrderId(order.getId());
        for (OrderItem item : items) {
            Seller seller = sellerRepo.findByIdForUpdate(item.getSeller().getId())
                    .orElseThrow(() -> ApiException.notFound("Seller not found."));
            seller.setTotalPendingEarnings(seller.getTotalPendingEarnings().add(item.getSellerEarning()));
            sellerRepo.save(seller);
        }
    }

    @Transactional
    public void releasePendingEarningsForItem(OrderItem item) {
        if (Boolean.TRUE.equals(item.getSellerCredited())) return;
        Seller seller = sellerRepo.findByIdForUpdate(item.getSeller().getId())
                .orElseThrow(() -> ApiException.notFound("Seller not found."));
        BigDecimal next = seller.getTotalPendingEarnings().subtract(item.getSellerEarning());
        seller.setTotalPendingEarnings(next.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : next);
        sellerRepo.save(seller);
    }

    public List<PaymentView> listForOrder(Long orderId) {
        return paymentRepo.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(this::toView).toList();
    }

    public PaymentView toView(Payment p) {
        return new PaymentView(p.getId(), p.getPaymentReference(), p.getPaymentMethod(),
                p.getAmount(), p.getStatus(), p.getSimulated(), p.getGatewayNote(),
                p.getPaidAt(), p.getCreatedAt());
    }

    private String generateRef(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
