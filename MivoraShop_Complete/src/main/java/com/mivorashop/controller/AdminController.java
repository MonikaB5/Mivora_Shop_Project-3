package com.mivorashop.controller;

import com.mivorashop.config.AuthContext;
import com.mivorashop.dto.Dtos.*;
import com.mivorashop.entity.Category;
import com.mivorashop.service.AdminService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AuthContext authContext;
    private final AdminService adminService;

    public AdminController(AuthContext authContext, AdminService adminService) {
        this.authContext = authContext;
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.getDashboard();
    }

    // Customers
    @GetMapping("/customers")
    public List<Map<String, Object>> listCustomers(HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.listCustomers();
    }

    @PutMapping("/customers/{id}")
    public Map<String, Object> updateCustomer(@PathVariable Long id,
                                              @Valid @RequestBody CustomerAdminUpdateRequest req,
                                              HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.updateCustomer(id, req);
    }

    @PatchMapping("/customers/{id}/status")
    public ApiMessage toggleCustomerStatus(@PathVariable Long id,
                                           @Valid @RequestBody StatusUpdateRequest req,
                                           HttpSession session) {
        authContext.requireAdmin(session);
        adminService.toggleCustomerStatus(id, req.status());
        return new ApiMessage("Customer status updated to " + req.status().toUpperCase());
    }

    // Sellers
    @GetMapping("/sellers")
    public List<Map<String, Object>> listSellers(HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.listSellers();
    }

    @PostMapping("/sellers/{id}/approve")
    public ApiMessage approveSeller(@PathVariable Long id, HttpSession session) {
        authContext.requireAdmin(session);
        adminService.updateSellerApproval(id, "APPROVED");
        return new ApiMessage("Seller approved successfully.");
    }

    @PostMapping("/sellers/{id}/reject")
    public ApiMessage rejectSeller(@PathVariable Long id, HttpSession session) {
        authContext.requireAdmin(session);
        adminService.updateSellerApproval(id, "REJECTED");
        return new ApiMessage("Seller application rejected.");
    }

    @GetMapping("/sellers/{id}/products")
    public List<ProductView> sellerProducts(@PathVariable Long id, HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.listSellerProducts(id);
    }

    // Categories & Products
    @GetMapping("/categories")
    public List<Category> listCategories(HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.listAllCategories();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public Category createCategory(@Valid @RequestBody CategoryRequest req, HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.createCategory(req);
    }

    @GetMapping("/products")
    public List<ProductView> listProducts(HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.listAllProducts();
    }

    @PutMapping("/products/{id}")
    public ProductView updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req, HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.updateProduct(id, req);
    }

    @DeleteMapping("/products/{id}")
    public ApiMessage deleteProduct(@PathVariable Long id, HttpSession session) {
        authContext.requireAdmin(session);
        adminService.deleteProduct(id);
        return new ApiMessage("Product removed successfully.");
    }

    // Orders
    @GetMapping("/orders")
    public List<OrderView> listOrders(HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.listAllOrders();
    }

    @PostMapping("/orders/{id}/cancel")
    public OrderView cancelOrder(@PathVariable Long id, @RequestBody(required = false) StatusUpdateRequest req,
                                 HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.cancelOrder(id, req != null ? req.note() : "Cancelled by admin");
    }

    @PostMapping("/orders/{id}/mark-cod-paid")
    public OrderView markCodPaid(@PathVariable Long id, HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.markCodPaid(id);
    }

    // Financial Reports
    @GetMapping("/reports/financial")
    public Map<String, Object> financialReports(HttpSession session) {
        authContext.requireAdmin(session);
        return adminService.getFinancialReports();
    }
}
