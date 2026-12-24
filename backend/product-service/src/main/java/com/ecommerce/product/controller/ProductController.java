package com.ecommerce.product.controller;

import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.dto.StockRequest;
import com.ecommerce.product.dto.AvailabilityResponse;
import com.ecommerce.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping("/products")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Create product - ADMIN")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
    }

    @GetMapping("/products")
    @Operation(summary = "Get all products - public")
    public List<ProductResponse> getAll() {
        return productService.getAll();
    }

    @GetMapping("/products/{id}")
    @Operation(summary = "Get product - public")
    public ProductResponse getById(@PathVariable Long id) {
        return productService.getById(id);
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update product - ADMIN")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Delete product - ADMIN")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/internal/products/{id}/availability")
    @Operation(summary = "Check stock - service-to-service")
    public AvailabilityResponse availability(@PathVariable Long id) {
        return productService.getAvailability(id);
    }

    @PostMapping("/internal/products/{id}/reserve")
    @Operation(summary = "Reserve stock - service-to-service")
    public AvailabilityResponse reserve(@PathVariable Long id, @Valid @RequestBody StockRequest request) {
        return productService.reserve(id, request);
    }

    @PostMapping("/internal/products/{id}/restore")
    @Operation(summary = "Restore stock - service-to-service")
    public AvailabilityResponse restore(@PathVariable Long id, @Valid @RequestBody StockRequest request) {
        return productService.restore(id, request);
    }
}
