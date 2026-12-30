package com.mivorashop.service;

import com.mivorashop.dto.Dtos.*;
import com.mivorashop.entity.Cart;
import com.mivorashop.entity.CartItem;
import com.mivorashop.entity.Customer;
import com.mivorashop.entity.Product;
import com.mivorashop.exception.ApiException;
import com.mivorashop.repository.CartItemRepository;
import com.mivorashop.repository.CartRepository;
import com.mivorashop.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    private final CartRepository cartRepo;
    private final CartItemRepository cartItemRepo;
    private final ProductRepository productRepo;

    public CartService(CartRepository cartRepo, CartItemRepository cartItemRepo, ProductRepository productRepo) {
        this.cartRepo = cartRepo;
        this.cartItemRepo = cartItemRepo;
        this.productRepo = productRepo;
    }

    @Transactional
    public Cart getOrCreateCart(Customer customer) {
        return cartRepo.findByCustomerId(customer.getId())
                .orElseGet(() -> cartRepo.save(new Cart(customer)));
    }

    @Transactional
    public CartView getCart(Customer customer) {
        Cart cart = getOrCreateCart(customer);
        return buildView(cart);
    }

    @Transactional
    public CartView addItem(Customer customer, CartItemRequest req) {
        Product product = productRepo.findById(req.productId())
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        if (!"ACTIVE".equalsIgnoreCase(product.getStatus())) {
            throw ApiException.badRequest("This product is no longer available.");
        }
        if (product.getStock() == null || product.getStock() < req.quantity()) {
            throw ApiException.badRequest("Only " + product.getStock() + " unit(s) available in stock.");
        }

        Cart cart = getOrCreateCart(customer);
        CartItem item = cartItemRepo.findByCartIdAndProductId(cart.getId(), product.getId()).orElse(null);

        if (item != null) {
            int updatedQty = item.getQuantity() + req.quantity();
            if (updatedQty > product.getStock()) {
                throw ApiException.badRequest("Cannot exceed available stock (" + product.getStock() + ").");
            }
            item.setQuantity(updatedQty);
        } else {
            item = new CartItem(cart, product, req.quantity());
        }
        cartItemRepo.save(item);
        return buildView(cart);
    }

    @Transactional
    public CartView updateQuantity(Customer customer, Long itemId, CartQuantityRequest req) {
        Cart cart = getOrCreateCart(customer);
        CartItem item = cartItemRepo.findById(itemId)
                .orElseThrow(() -> ApiException.notFound("Cart item not found."));
        if (!item.getCart().getId().equals(cart.getId())) {
            throw ApiException.forbidden("You do not have permission to modify this cart item.");
        }
        Product product = item.getProduct();
        if (product.getStock() == null || req.quantity() > product.getStock()) {
            throw ApiException.badRequest("Only " + product.getStock() + " unit(s) available in stock.");
        }
        item.setQuantity(req.quantity());
        cartItemRepo.save(item);
        return buildView(cart);
    }

    @Transactional
    public CartView removeItem(Customer customer, Long itemId) {
        Cart cart = getOrCreateCart(customer);
        CartItem item = cartItemRepo.findById(itemId)
                .orElseThrow(() -> ApiException.notFound("Cart item not found."));
        if (!item.getCart().getId().equals(cart.getId())) {
            throw ApiException.forbidden("You do not have permission to remove this cart item.");
        }
        cartItemRepo.delete(item);
        return buildView(cart);
    }

    @Transactional
    public CartView clearCart(Customer customer) {
        Cart cart = getOrCreateCart(customer);
        cartItemRepo.deleteByCartId(cart.getId());
        return buildView(cart);
    }

    private CartView buildView(Cart cart) {
        List<CartItem> items = cartItemRepo.findByCartIdOrderByCreatedAtAsc(cart.getId());
        List<CartItemView> views = items.stream().map(ci -> {
            Product p = ci.getProduct();
            BigDecimal unit = p.getEffectivePrice();
            BigDecimal lineTotal = unit.multiply(BigDecimal.valueOf(ci.getQuantity()));
            return new CartItemView(
                    ci.getId(),
                    p.getId(),
                    p.getName(),
                    p.getCategory() != null ? p.getCategory().getName() : "",
                    p.getSeller() != null ? p.getSeller().getShopName() : "",
                    p.getImageUrl(),
                    unit,
                    p.getStock(),
                    ci.getQuantity(),
                    lineTotal
            );
        }).toList();

        int totalItems = views.stream().mapToInt(CartItemView::quantity).sum();
        BigDecimal subtotal = views.stream()
                .map(CartItemView::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal delivery = BigDecimal.ZERO; // Free delivery across MivoraShop catalog
        BigDecimal total = subtotal.add(delivery);

        return new CartView(cart.getId(), views, totalItems, subtotal, delivery, total);
    }
}
