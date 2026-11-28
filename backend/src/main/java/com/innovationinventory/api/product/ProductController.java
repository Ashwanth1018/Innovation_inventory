package com.innovationinventory.api.product;

import com.innovationinventory.api.shared.ProductNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Arrays;

@RestController
public class ProductController {

    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping("/api/products")
    public List<Product> getProducts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(required = false) String q) {
        return productRepository.findFiltered(category, brand, inStock, q);
    }

    @GetMapping("/api/products/batch")
    public List<Product> getProductsBySkuBatch(@RequestParam String skus) {
        List<String> requestedSkus = Arrays.stream(skus.split(","))
                .map(String::trim)
                .filter(sku -> !sku.isEmpty())
                .distinct()
                .toList();
        if (requestedSkus.isEmpty() || requestedSkus.size() > 3) {
            throw new IllegalArgumentException("Compare lookup requires 1 to 3 product SKUs");
        }
        return productRepository.findAllBySkuInOrderByIdAsc(requestedSkus);
    }

    @GetMapping("/api/products/{sku}")
    public Product getProductBySku(@PathVariable String sku) {
        return productRepository.findBySku(sku)
                .orElseThrow(() -> new ProductNotFoundException(sku));
    }
}
