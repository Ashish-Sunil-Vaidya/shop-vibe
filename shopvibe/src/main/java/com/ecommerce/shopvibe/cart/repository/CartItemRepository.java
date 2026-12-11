package com.ecommerce.shopvibe.cart.repository;

import com.ecommerce.shopvibe.cart.model.Cart;
import com.ecommerce.shopvibe.cart.model.CartItem;
import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.model.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    Optional<CartItem> findByCartAndProductAndVariant(Cart cart, Product product, ProductVariant variant);
    Optional<CartItem> findByCartAndProductAndVariantIsNull(Cart cart, Product product);
}
