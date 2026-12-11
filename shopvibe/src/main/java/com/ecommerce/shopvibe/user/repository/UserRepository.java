package com.ecommerce.shopvibe.user.repository;

import com.ecommerce.shopvibe.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    long countByRole(com.ecommerce.shopvibe.user.model.Role role);
    java.util.List<User> findByRole(com.ecommerce.shopvibe.user.model.Role role);
}
