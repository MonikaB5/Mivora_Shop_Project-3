package com.mivorashop.controller;

import com.mivorashop.config.AuthContext;
import com.mivorashop.dto.Dtos.*;
import com.mivorashop.service.FileStorageService;
import com.mivorashop.service.SellerService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/seller")
public class SellerController {

    private final AuthContext authContext;
    private final SellerService sellerService;
    private final FileStorageService fileStorageService;

    public SellerController(AuthContext authContext, SellerService sellerService, FileStorageService fileStorageService) {
        this.authContext = authContext;
        this.sellerService = sellerService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(HttpSession session) {
        return sellerService.getDashboard(authContext.requireApprovedSeller(session));
    }

    @GetMapping("/products")
    public List<ProductView> listProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String availability,
            HttpSession session) {
        return sellerService.listProducts(authContext.requireApprovedSeller(session), q, categoryId, availability);
    }

    @GetMapping("/products/{id}")
    public ProductView getProduct(@PathVariable Long id, HttpSession session) {
        return sellerService.getProduct(authContext.requireApprovedSeller(session), id);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductView createProduct(@Valid @RequestBody ProductRequest req, HttpSession session) {
        return sellerService.createProduct(authContext.requireApprovedSeller(session), req);
    }

    @PutMapping("/products/{id}")
    public ProductView updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req, HttpSession session) {
        return sellerService.updateProduct(authContext.requireApprovedSeller(session), id, req);
    }

    @PatchMapping("/products/{id}/status")
    public ProductView toggleStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest req, HttpSession session) {
        return sellerService.toggleProductStatus(authContext.requireApprovedSeller(session), id, req.status());
    }

    @DeleteMapping("/products/{id}")
    public ApiMessage deleteProduct(@PathVariable Long id, HttpSession session) {
        sellerService.deleteProduct(authContext.requireApprovedSeller(session), id);
        return new ApiMessage("Product deleted successfully.");
    }

    @PostMapping("/products/upload-image")
    public Map<String, String> uploadImage(@RequestParam("file") MultipartFile file, HttpSession session) {
        authContext.requireApprovedSeller(session);
        String url = fileStorageService.storeProductImage(file);
        return Map.of("imageUrl", url, "message", "Image uploaded successfully.");
    }

    @PostMapping("/products/upload-images")
    public Map<String, Object> uploadImages(@RequestParam("files") MultipartFile[] files, HttpSession session) {
        authContext.requireApprovedSeller(session);
        List<String> urls = fileStorageService.storeProductImages(files);
        return Map.of("imageUrls", urls, "message", urls.size() + " image(s) uploaded successfully.");
    }

    @GetMapping("/orders")
    public List<OrderItemView> listOrders(HttpSession session) {
        return sellerService.listOrders(authContext.requireApprovedSeller(session));
    }

    @PutMapping("/orders/{orderItemId}/status")
    public OrderItemView updateOrderItemStatus(@PathVariable Long orderItemId,
                                               @Valid @RequestBody StatusUpdateRequest req,
                                               HttpSession session) {
        return sellerService.updateOrderItemStatus(authContext.requireApprovedSeller(session), orderItemId, req);
    }

    @PostMapping("/orders/{orderItemId}/collect-cod")
    public OrderItemView collectCod(@PathVariable Long orderItemId, HttpSession session) {
        return sellerService.collectCodPayment(authContext.requireApprovedSeller(session), orderItemId);
    }

    @GetMapping("/earnings")
    public Map<String, Object> earnings(HttpSession session) {
        return sellerService.getEarningsSummary(authContext.requireApprovedSeller(session));
    }

    @GetMapping("/transactions")
    public List<SellerTransactionView> transactions(HttpSession session) {
        return sellerService.listTransactions(authContext.requireApprovedSeller(session));
    }
}
