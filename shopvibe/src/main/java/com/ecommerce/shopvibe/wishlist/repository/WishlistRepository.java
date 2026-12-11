package com.ecommerce.shopvibe.wishlist.repository;

import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.wishlist.model.Wishlist;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WishlistRepository extends JpaRepository<Wishlist, Long> {

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Wishlist> findWithItemsByUser(User user);

    Optional<Wishlist> findByUser(User user);
}
