package com.mivorashop.controller;

import com.mivorashop.config.AuthContext;
import com.mivorashop.dto.Dtos.*;
import com.mivorashop.service.OrderService;
import com.mivorashop.service.PaymentService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final AuthContext authContext;
    private final OrderService orderService;
    private final PaymentService paymentService;

    public OrderController(AuthContext authContext, OrderService orderService, PaymentService paymentService) {
        this.authContext = authContext;
        this.orderService = orderService;
        this.paymentService = paymentService;
    }

    @PostMapping("/orders/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderView checkout(@Valid @RequestBody CheckoutRequest req, HttpSession session) {
        return orderService.checkout(authContext.requireCustomer(session), req);
    }

    @GetMapping("/orders/my-orders")
    public List<OrderView> myOrders(HttpSession session) {
        return orderService.listCustomerOrders(authContext.requireCustomer(session));
    }

    @GetMapping("/orders/{id}")
    public OrderView getOrder(@PathVariable Long id, HttpSession session) {
        return orderService.getCustomerOrder(authContext.requireCustomer(session), id);
    }

    @PutMapping("/orders/{id}/shipping")
    public OrderView updateShipping(@PathVariable Long id, @Valid @RequestBody UpdateOrderShippingRequest req,
                                    HttpSession session) {
        return orderService.updateOrderShipping(authContext.requireCustomer(session), id, req);
    }

    @PostMapping("/orders/{id}/cancel")
    public OrderView cancelOrder(@PathVariable Long id, HttpSession session) {
        return orderService.cancelCustomerOrder(authContext.requireCustomer(session), id);
    }

    @PostMapping("/payments/orders/{orderId}/simulate")
    public PaymentView simulatePayment(@PathVariable Long orderId, @Valid @RequestBody SimulatePaymentRequest req,
                                       HttpSession session) {
        return paymentService.simulateOnlinePayment(authContext.requireCustomer(session), orderId, req);
    }
}
