package com.ecommerce.shopvibe.catalog.service;

import com.ecommerce.shopvibe.catalog.dto.*;
import com.ecommerce.shopvibe.catalog.model.*;
import com.ecommerce.shopvibe.catalog.repository.*;
import com.ecommerce.shopvibe.common.dto.PageResponse;
import com.ecommerce.shopvibe.common.exception.BadRequestException;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            BrandRepository brandRepository
    ) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryDto> getProducts(
            String search,
            Long categoryId,
            Long brandId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        Sort sort;
        String sortField = "createdAt";
        if ("price".equalsIgnoreCase(sortBy)) {
            sortField = "basePrice";
        } else if ("name".equalsIgnoreCase(sortBy)) {
            sortField = "name";
        }

        if ("asc".equalsIgnoreCase(sortDir)) {
            sort = Sort.by(sortField).ascending();
        } else {
            sort = Sort.by(sortField).descending();
        }

        Pageable pageable = PageRequest.of(page, size, sort);
        Specification<Product> spec = ProductSpecification.filter(
                search,
                categoryId,
                brandId,
                minPrice,
                maxPrice,
                ProductStatus.PUBLISHED
        );

        Page<Product> productPage = productRepository.findAll(spec, pageable);
        Page<ProductSummaryDto> dtoPage = productPage.map(ProductSummaryDto::fromEntity);

        return PageResponse.of(dtoPage);
    }

    @Transactional(readOnly = true)
    public ProductDetailDto getProductById(Long id) {
        Product product = productRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return ProductDetailDto.fromEntity(product);
    }

    @Transactional(readOnly = true)
    public ProductDetailDto getProductBySlug(String slug) {
        Product product = productRepository.findWithDetailsBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with slug: " + slug));
        return ProductDetailDto.fromEntity(product);
    }

    @Transactional
    public ProductDetailDto createProduct(ProductCreateRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));

        Brand brand = brandRepository.findById(request.getBrandId())
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found with id: " + request.getBrandId()));

        String baseSlug = CategoryService.toSlug(request.getName());
        String slug = baseSlug;
        int counter = 1;
        while (productRepository.existsBySlug(slug)) {
            slug = baseSlug + "-" + counter;
            counter++;
        }

        Product product = new Product(
                request.getName().trim(),
                slug,
                request.getDescription(),
                request.getBasePrice(),
                request.getDiscountPercentage(),
                category,
                brand
        );

        if (request.getImages() != null && !request.getImages().isEmpty()) {
            for (ProductImageDto imgDto : request.getImages()) {
                ProductImage image = new ProductImage(
                        imgDto.getImageUrl(),
                        imgDto.isPrimary(),
                        imgDto.getSortOrder() != null ? imgDto.getSortOrder() : 0
                );
                product.addImage(image);
            }
        }

        if (request.getVariants() != null && !request.getVariants().isEmpty()) {
            for (ProductVariantDto varDto : request.getVariants()) {
                String sku = varDto.getSku() != null && !varDto.getSku().isBlank()
                        ? varDto.getSku()
                        : "SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                BigDecimal price = varDto.getPrice() != null ? varDto.getPrice() : request.getBasePrice();
                ProductVariant variant = new ProductVariant(
                        sku,
                        varDto.getTitle(),
                        price,
                        varDto.getStockQuantity()
                );
                product.addVariant(variant);
            }
        } else {
            // Default single variant if none provided
            ProductVariant defaultVariant = new ProductVariant(
                    "SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                    "Standard",
                    request.getBasePrice(),
                    50
            );
            product.addVariant(defaultVariant);
        }

        Product saved = productRepository.save(product);
        return ProductDetailDto.fromEntity(saved);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        product.setStatus(ProductStatus.ARCHIVED);
        productRepository.save(product);
    }
}
