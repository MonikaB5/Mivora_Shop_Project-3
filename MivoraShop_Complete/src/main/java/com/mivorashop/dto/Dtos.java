package com.mivorashop.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    // ================= AUTH =================
    public record CustomerRegisterRequest(
            @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 160) String email,
            @NotBlank(message = "Phone number is required") @Pattern(regexp = "^[0-9+\\-\\s]{8,20}$", message = "Enter a valid phone number") String phone,
            @NotBlank(message = "Address is required") @Size(max = 500) String address,
            @NotBlank(message = "Password is required") @Size(min = 6, max = 72, message = "Password must be at least 6 characters") String password,
            @NotBlank(message = "Confirm password is required") String confirmPassword
    ) {}

    public record SellerRegisterRequest(
            @NotBlank(message = "Seller name is required") @Size(max = 120) String sellerName,
            @NotBlank(message = "Shop name is required") @Size(max = 150) String shopName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 160) String email,
            @NotBlank(message = "Phone number is required") @Pattern(regexp = "^[0-9+\\-\\s]{8,20}$", message = "Enter a valid phone number") String phone,
            @NotBlank(message = "Address is required") @Size(max = 500) String address,
            @Size(max = 2000) String businessDetails,
            @Size(max = 1000) String businessDocument,
            @NotBlank(message = "Password is required") @Size(min = 6, max = 72, message = "Password must be at least 6 characters") String password,
            @NotBlank(message = "Confirm password is required") String confirmPassword
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Password is required") String password,
            String expectedRole
    ) {}

    public record UserSessionView(
            Long userId,
            Long profileId,
            String fullName,
            String email,
            String phone,
            String role,
            String status,
            String shopName,
            String approvalStatus,
            String defaultAddress,
            long unreadNotifications
    ) {}

    // ================= PROFILE / ADDRESS =================
    public record ProfileUpdateRequest(
            @NotBlank @Size(max = 120) String fullName,
            @Pattern(regexp = "^[0-9+\\-\\s]{8,20}$", message = "Enter a valid phone number") String phone,
            @Size(max = 500) String defaultAddress,
            @Size(max = 150) String shopName,
            @Size(max = 500) String shopAddress,
            @Size(max = 2000) String businessDetails
    ) {}

    public record AddressRequest(
            @NotBlank(message = "Recipient name is required") @Size(max = 120) String recipientName,
            @NotBlank(message = "Phone is required") @Pattern(regexp = "^[0-9+\\-\\s]{8,20}$", message = "Enter a valid phone number") String phone,
            @NotBlank(message = "Address line 1 is required") @Size(max = 250) String addressLine1,
            @Size(max = 250) String addressLine2,
            @NotBlank(message = "City is required") @Size(max = 100) String city,
            @NotBlank(message = "State is required") @Size(max = 100) String state,
            @NotBlank(message = "Pincode is required") @Pattern(regexp = "^[0-9]{4,10}$", message = "Enter a valid pincode") String pincode,
            Boolean isDefault
    ) {}

    public record AddressView(
            Long id,
            String recipientName,
            String phone,
            String addressLine1,
            String addressLine2,
            String city,
            String state,
            String pincode,
            Boolean isDefault,
            String formatted
    ) {}

    // ================= CATEGORY / PRODUCT =================
    public record CategoryRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 300) String description,
            @Size(max = 60) String icon,
            @Size(max = 100) String parentCategory,
            Boolean active
    ) {}

    public record CategoryView(
            Long id,
            String name,
            String description,
            String icon,
            String parentCategory,
            Boolean active,
            long productCount
    ) {}

    public record ProductRequest(
            @NotBlank(message = "Product name is required") @Size(max = 180) String name,
            @Size(max = 60) String sku,
            @Size(max = 100) String brand,
            @NotBlank(message = "Description is required") @Size(max = 2000) String description,
            @NotNull(message = "Category is required") Long categoryId,
            @NotNull(message = "Price is required") @DecimalMin(value = "1.00", message = "Price must be at least ₹1") BigDecimal price,
            @DecimalMin(value = "0.01", message = "Discounted price must be positive") BigDecimal discountedPrice,
            BigDecimal originalPrice,
            @NotNull(message = "Stock is required") @Min(value = 0, message = "Stock cannot be negative") Integer stock,
            @Min(0) Integer lowStockThreshold,
            @Size(max = 255) String sizes,
            @Size(max = 255) String colors,
            @Size(max = 500) String imageUrl,
            List<String> images,
            String status
    ) {}

    public record ProductView(
            Long id,
            String name,
            String sku,
            String brand,
            String description,
            Long categoryId,
            String categoryName,
            String parentCategory,
            Long sellerId,
            String shopName,
            BigDecimal price,
            BigDecimal discountedPrice,
            BigDecimal effectivePrice,
            BigDecimal originalPrice,
            Integer stock,
            Integer lowStockThreshold,
            String sizes,
            String colors,
            String imageUrl,
            List<String> images,
            String status,
            LocalDateTime createdAt
    ) {}

    // ================= CART =================
    public record CartItemRequest(
            @NotNull Long productId,
            @NotNull @Min(1) @Max(99) Integer quantity
    ) {}

    public record CartQuantityRequest(
            @NotNull @Min(1) @Max(99) Integer quantity
    ) {}

    public record CartItemView(
            Long id,
            Long productId,
            String productName,
            String categoryName,
            String shopName,
            String imageUrl,
            BigDecimal unitPrice,
            Integer availableStock,
            Integer quantity,
            BigDecimal lineTotal
    ) {}

    public record CartView(
            Long cartId,
            List<CartItemView> items,
            int totalItems,
            BigDecimal subtotal,
            BigDecimal deliveryCharge,
            BigDecimal totalAmount
    ) {}

    // ================= ORDERS / PAYMENTS =================
    public record CheckoutRequest(
            Long addressId,
            @Size(max = 120) String shippingName,
            @Size(max = 20) String shippingPhone,
            @Size(max = 600) String shippingAddress,
            @NotBlank(message = "Select a payment method") String paymentMethod, // COD, SIMULATED_ONLINE, DEMO_QR
            @Size(max = 100) String idempotencyKey,
            @Size(max = 500) String notes
    ) {}

    public record SimulatePaymentRequest(
            @NotBlank String outcome, // SUCCESS or FAILED
            String method,            // SIMULATED_ONLINE or DEMO_QR
            String gatewayNote
    ) {}

    public record UpdateOrderShippingRequest(
            @NotBlank @Size(max = 120) String shippingName,
            @NotBlank @Size(max = 20) String shippingPhone,
            @NotBlank @Size(max = 600) String shippingAddress,
            @Size(max = 500) String notes
    ) {}

    public record StatusUpdateRequest(
            @NotBlank String status,
            String note
    ) {}

    public record OrderItemView(
            Long id,
            Long orderId,
            String orderNumber,
            Long productId,
            String productName,
            String productImage,
            Long sellerId,
            String shopName,
            BigDecimal unitPrice,
            Integer quantity,
            BigDecimal lineTotal,
            BigDecimal commissionRate,
            BigDecimal commissionAmount,
            BigDecimal sellerEarning,
            String itemStatus,
            Boolean sellerCredited,
            String orderPaymentMethod,
            String orderPaymentStatus,
            String customerName,
            String shippingPhone,
            String shippingAddress,
            LocalDateTime orderedAt
    ) {}

    public record PaymentView(
            Long id,
            String paymentReference,
            String paymentMethod,
            BigDecimal amount,
            String status,
            Boolean simulated,
            String gatewayNote,
            LocalDateTime paidAt,
            LocalDateTime createdAt
    ) {}

    public record OrderView(
            Long id,
            String orderNumber,
            Long customerId,
            String customerName,
            String customerEmail,
            String shippingName,
            String shippingPhone,
            String shippingAddress,
            BigDecimal totalAmount,
            String paymentMethod,
            String paymentStatus,
            String orderStatus,
            String notes,
            String confirmationMessage,
            LocalDateTime createdAt,
            List<OrderItemView> items,
            List<PaymentView> payments
    ) {}

    // ================= EARNINGS / ADMIN =================
    public record SellerTransactionView(
            Long id,
            String transactionReference,
            Long orderId,
            String orderNumber,
            Long orderItemId,
            String productName,
            Integer quantity,
            BigDecimal grossAmount,
            BigDecimal commissionRate,
            BigDecimal commissionAmount,
            BigDecimal netEarning,
            String status,
            String description,
            LocalDateTime createdAt
    ) {}

    public record CustomerAdminUpdateRequest(
            @NotBlank @Size(max = 120) String fullName,
            @Size(max = 20) String phone,
            @Size(max = 500) String defaultAddress,
            String status
    ) {}

    public record NotificationView(
            Long id,
            String title,
            String message,
            String type,
            Boolean isRead,
            Long relatedEntityId,
            LocalDateTime createdAt
    ) {}

    public record ApiMessage(String message, Object data) {
        public ApiMessage(String message) { this(message, null); }
    }
}
