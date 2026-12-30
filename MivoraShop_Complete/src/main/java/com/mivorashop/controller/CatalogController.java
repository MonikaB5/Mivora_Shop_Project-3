package com.mivorashop.controller;

import com.mivorashop.dto.Dtos.CategoryView;
import com.mivorashop.dto.Dtos.ProductView;
import com.mivorashop.service.CatalogService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "MivoraShop API");
    }

    @GetMapping("/products")
    public List<ProductView> listProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String parentCategory,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false, defaultValue = "newest") String sort) {
        return catalogService.browseProducts(q, categoryId, parentCategory, minPrice, maxPrice, sort);
    }

    @GetMapping("/products/{id}")
    public ProductView getProduct(@PathVariable Long id) {
        return catalogService.getActiveProduct(id);
    }

    @GetMapping("/categories")
    public List<CategoryView> listCategories() {
        return catalogService.getActiveCategories();
    }
}
