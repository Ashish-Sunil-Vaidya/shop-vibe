package com.ecommerce.shopvibe.wishlist.service;

import com.ecommerce.shopvibe.cart.dto.AddToCartRequest;
import com.ecommerce.shopvibe.cart.service.CartService;
import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.repository.ProductRepository;
import com.ecommerce.shopvibe.common.exception.BadRequestException;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.wishlist.dto.WishlistDto;
import com.ecommerce.shopvibe.wishlist.model.Wishlist;
import com.ecommerce.shopvibe.wishlist.model.WishlistItem;
import com.ecommerce.shopvibe.wishlist.repository.WishlistItemRepository;
import com.ecommerce.shopvibe.wishlist.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final ProductRepository productRepository;
    private final CartService cartService;

    public WishlistService(
            WishlistRepository wishlistRepository,
            WishlistItemRepository wishlistItemRepository,
            ProductRepository productRepository,
            CartService cartService
    ) {
        this.wishlistRepository = wishlistRepository;
        this.wishlistItemRepository = wishlistItemRepository;
        this.productRepository = productRepository;
        this.cartService = cartService;
    }

    @Transactional
    public Wishlist getOrCreateWishlist(User user) {
        return wishlistRepository.findWithItemsByUser(user)
                .orElseGet(() -> wishlistRepository.save(new Wishlist(user)));
    }

    @Transactional(readOnly = true)
    public WishlistDto getWishlist(User user) {
        Wishlist wishlist = wishlistRepository.findWithItemsByUser(user)
                .orElseGet(() -> new Wishlist(user));
        return WishlistDto.fromEntity(wishlist);
    }

    @Transactional
    public WishlistDto addToWishlist(User user, Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));

        Wishlist wishlist = getOrCreateWishlist(user);

        if (!wishlistItemRepository.existsByWishlistAndProduct(wishlist, product)) {
            WishlistItem item = new WishlistItem(wishlist, product);
            wishlist.addItem(item);
            wishlist = wishlistRepository.save(wishlist);
        }

        return WishlistDto.fromEntity(wishlist);
    }

    @Transactional
    public WishlistDto removeFromWishlist(User user, Long productId) {
        Wishlist wishlist = getOrCreateWishlist(user);
        wishlist.getItems().removeIf(item -> item.getProduct().getId().equals(productId));
        wishlist = wishlistRepository.save(wishlist);
        return WishlistDto.fromEntity(wishlist);
    }

    @Transactional
    public WishlistDto moveToCart(User user, Long productId) {
        // Add to cart
        cartService.addToCart(user, new AddToCartRequest(productId, null, 1));

        // Remove from wishlist
        return removeFromWishlist(user, productId);
    }
}
