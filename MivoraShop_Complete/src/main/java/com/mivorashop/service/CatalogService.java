package com.mivorashop.service;

import com.mivorashop.dto.Dtos.CategoryView;
import com.mivorashop.dto.Dtos.ProductView;
import com.mivorashop.entity.Category;
import com.mivorashop.entity.Product;
import com.mivorashop.entity.ProductImage;
import com.mivorashop.exception.ApiException;
import com.mivorashop.repository.CategoryRepository;
import com.mivorashop.repository.ProductImageRepository;
import com.mivorashop.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class CatalogService {

    private final ProductRepository productRepo;
    private final CategoryRepository categoryRepo;
    private final ProductImageRepository productImageRepo;

    public CatalogService(ProductRepository productRepo,
                          CategoryRepository categoryRepo,
                          ProductImageRepository productImageRepo) {
        this.productRepo = productRepo;
        this.categoryRepo = categoryRepo;
        this.productImageRepo = productImageRepo;
    }

    @Transactional(readOnly = true)
    public List<ProductView> browseProducts(String keyword, Long categoryId, String parentCategory,
                                            BigDecimal minPrice, BigDecimal maxPrice, String sort) {
        String cleanKeyword = keyword == null ? null : keyword.trim();
        List<Product> list = productRepo.searchActive(cleanKeyword, categoryId, minPrice, maxPrice);

        if (parentCategory != null && !parentCategory.isBlank()) {
            String pc = parentCategory.trim().toLowerCase();
            list = list.stream()
                    .filter(p -> p.getCategory() != null
                            && p.getCategory().getParentCategory() != null
                            && p.getCategory().getParentCategory().toLowerCase().equals(pc))
                    .toList();
        }

        Comparator<Product> comparator = switch (sort == null ? "newest" : sort.toLowerCase()) {
            case "price_asc" -> Comparator.comparing(Product::getEffectivePrice);
            case "price_desc" -> Comparator.comparing(Product::getEffectivePrice).reversed();
            case "name_asc" -> Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparing(Product::getCreatedAt).reversed();
        };

        return list.stream().sorted(comparator).map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public ProductView getActiveProduct(Long id) {
        Product p = productRepo.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        if (!"ACTIVE".equalsIgnoreCase(p.getStatus())) {
            throw ApiException.notFound("Product is currently unavailable.");
        }
        return toView(p);
    }

    @Transactional(readOnly = true)
    public List<CategoryView> getActiveCategories() {
        List<Product> activeProducts = productRepo.findByStatusOrderByCreatedAtDesc("ACTIVE");
        Map<Long, Long> counts = new HashMap<>();
        for (Product p : activeProducts) {
            if (p.getCategory() != null) {
                counts.merge(p.getCategory().getId(), 1L, Long::sum);
            }
        }
        return categoryRepo.findByActiveTrueOrderByNameAsc().stream()
                .map(c -> new CategoryView(
                        c.getId(), c.getName(), c.getDescription(), c.getIcon(),
                        c.getParentCategory() != null ? c.getParentCategory() : "Kitchen & Living",
                        c.getActive(),
                        counts.getOrDefault(c.getId(), 0L)
                ))
                .toList();
    }

    public ProductView toView(Product p) {
        Category c = p.getCategory();
        List<String> imgs = productImageRepo.findByProductIdOrderBySortOrderAscIdAsc(p.getId())
                .stream().map(ProductImage::getImageUrl).toList();
        if (imgs.isEmpty() && p.getImageUrl() != null && !p.getImageUrl().isBlank()) {
            imgs = List.of(p.getImageUrl());
        }
        String primary = (p.getImageUrl() != null && !p.getImageUrl().isBlank())
                ? p.getImageUrl()
                : (imgs.isEmpty() ? "/images/products/default-product.svg" : imgs.get(0));

        return new ProductView(
                p.getId(),
                p.getName(),
                p.getSku(),
                p.getBrand(),
                p.getDescription(),
                c != null ? c.getId() : null,
                c != null ? c.getName() : "Uncategorized",
                c != null ? c.getParentCategory() : "",
                p.getSeller() != null ? p.getSeller().getId() : null,
                p.getSeller() != null ? p.getSeller().getShopName() : "MivoraShop",
                p.getPrice(),
                p.getDiscountedPrice(),
                p.getEffectivePrice(),
                p.getOriginalPrice(),
                p.getStock(),
                p.getLowStockThreshold(),
                p.getSizes(),
                p.getColors(),
                primary,
                imgs,
                p.getStatus(),
                p.getCreatedAt()
        );
    }
}
