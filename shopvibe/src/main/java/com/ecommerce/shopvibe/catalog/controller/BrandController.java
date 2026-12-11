package com.ecommerce.shopvibe.catalog.controller;

import com.ecommerce.shopvibe.catalog.dto.BrandDto;
import com.ecommerce.shopvibe.catalog.dto.BrandRequest;
import com.ecommerce.shopvibe.catalog.service.BrandService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/brands")
public class BrandController {

    private final BrandService brandService;

    public BrandController(BrandService brandService) {
        this.brandService = brandService;
    }

    @GetMapping
    public ResponseEntity<List<BrandDto>> getAllBrands() {
        return ResponseEntity.ok(brandService.getAllBrands());
    }

    @GetMapping("/{slug}")
    public ResponseEntity<BrandDto> getBrandBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(brandService.getBrandBySlug(slug));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SELLER')")
    public ResponseEntity<BrandDto> createBrand(@Valid @RequestBody BrandRequest request) {
        BrandDto created = brandService.createBrand(request);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }
}
