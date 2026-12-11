package com.ecommerce.shopvibe.cart.repository;

import com.ecommerce.shopvibe.cart.model.Cart;
import com.ecommerce.shopvibe.user.model.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {

    @EntityGraph(attributePaths = {"items", "items.product", "items.variant"})
    Optional<Cart> findWithItemsByUser(User user);

    Optional<Cart> findByUser(User user);

    Optional<Cart> findByUserId(Long userId);
}
