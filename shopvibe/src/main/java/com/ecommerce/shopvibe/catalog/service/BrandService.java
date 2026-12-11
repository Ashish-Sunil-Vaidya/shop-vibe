package com.ecommerce.shopvibe.catalog.service;

import com.ecommerce.shopvibe.catalog.dto.BrandDto;
import com.ecommerce.shopvibe.catalog.dto.BrandRequest;
import com.ecommerce.shopvibe.catalog.model.Brand;
import com.ecommerce.shopvibe.catalog.repository.BrandRepository;
import com.ecommerce.shopvibe.common.exception.BadRequestException;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class BrandService {

    private final BrandRepository brandRepository;

    public BrandService(BrandRepository brandRepository) {
        this.brandRepository = brandRepository;
    }

    @Transactional(readOnly = true)
    public List<BrandDto> getAllBrands() {
        return brandRepository.findAllByActiveTrueOrderByNameAsc()
                .stream()
                .map(BrandDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public BrandDto getBrandBySlug(String slug) {
        Brand brand = brandRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found with slug: " + slug));
        return BrandDto.fromEntity(brand);
    }

    @Transactional
    public BrandDto createBrand(BrandRequest request) {
        String slug = CategoryService.toSlug(request.getName());
        if (brandRepository.existsByName(request.getName())) {
            throw new BadRequestException("Brand with name '" + request.getName() + "' already exists");
        }

        Brand brand = new Brand(
                request.getName().trim(),
                slug,
                request.getLogoUrl()
        );

        Brand saved = brandRepository.save(brand);
        return BrandDto.fromEntity(saved);
    }
}
