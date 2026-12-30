package com.mivorashop.controller;

import com.mivorashop.config.AuthContext;
import com.mivorashop.dto.Dtos.*;
import com.mivorashop.service.CartService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final AuthContext authContext;
    private final CartService cartService;

    public CartController(AuthContext authContext, CartService cartService) {
        this.authContext = authContext;
        this.cartService = cartService;
    }

    @GetMapping
    public CartView getCart(HttpSession session) {
        return cartService.getCart(authContext.requireCustomer(session));
    }

    @PostMapping("/items")
    public CartView addItem(@Valid @RequestBody CartItemRequest req, HttpSession session) {
        return cartService.addItem(authContext.requireCustomer(session), req);
    }

    @PutMapping("/items/{id}")
    public CartView updateQuantity(@PathVariable Long id, @Valid @RequestBody CartQuantityRequest req, HttpSession session) {
        return cartService.updateQuantity(authContext.requireCustomer(session), id, req);
    }

    @DeleteMapping("/items/{id}")
    public CartView removeItem(@PathVariable Long id, HttpSession session) {
        return cartService.removeItem(authContext.requireCustomer(session), id);
    }

    @DeleteMapping
    public CartView clearCart(HttpSession session) {
        return cartService.clearCart(authContext.requireCustomer(session));
    }
}
