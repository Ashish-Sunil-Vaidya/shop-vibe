package com.ecommerce.shopvibe.wishlist.repository;

import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.wishlist.model.Wishlist;
import com.ecommerce.shopvibe.wishlist.model.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WishlistItemRepository extends JpaRepository<WishlistItem, Long> {
    Optional<WishlistItem> findByWishlistAndProduct(Wishlist wishlist, Product product);
    boolean existsByWishlistAndProduct(Wishlist wishlist, Product product);
    void deleteByWishlistAndProduct(Wishlist wishlist, Product product);
}
