package com.ecommerce.shopvibe.catalog.repository;

import com.ecommerce.shopvibe.catalog.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByActiveTrueOrderByNameAsc();
    Optional<Category> findBySlug(String slug);
    boolean existsByName(String name);
}
