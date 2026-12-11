package com.ecommerce.shopvibe.cart.service;

import com.ecommerce.shopvibe.cart.dto.*;
import com.ecommerce.shopvibe.cart.model.Cart;
import com.ecommerce.shopvibe.cart.model.CartItem;
import com.ecommerce.shopvibe.cart.repository.CartItemRepository;
import com.ecommerce.shopvibe.cart.repository.CartRepository;
import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.model.ProductStatus;
import com.ecommerce.shopvibe.catalog.model.ProductVariant;
import com.ecommerce.shopvibe.catalog.repository.ProductRepository;
import com.ecommerce.shopvibe.common.exception.BadRequestException;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.user.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository
    ) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public Cart getOrCreateCart(User user) {
        return cartRepository.findWithItemsByUser(user)
                .orElseGet(() -> cartRepository.save(new Cart(user)));
    }

    @Transactional(readOnly = true)
    public CartDto getCart(User user) {
        Cart cart = cartRepository.findWithItemsByUser(user)
                .orElseGet(() -> new Cart(user));
        return CartDto.fromEntity(cart);
    }

    @Transactional
    public CartDto addToCart(User user, AddToCartRequest req) {
        Product product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + req.getProductId()));

        if (product.getStatus() != ProductStatus.PUBLISHED) {
            throw new BadRequestException("This product is currently unavailable.");
        }

        ProductVariant variant = null;
        int availableStock;

        if (req.getVariantId() != null) {
            variant = product.getVariants().stream()
                    .filter(v -> v.getId().equals(req.getVariantId()))
                    .findFirst()
                    .orElseThrow(() -> new BadRequestException("Selected variant does not exist on this product."));
            availableStock = variant.getStockQuantity();
        } else {
            availableStock = product.getTotalStock();
        }

        if (availableStock <= 0) {
            throw new BadRequestException("This item is currently out of stock.");
        }

        Cart cart = getOrCreateCart(user);

        // Check if matching item already exists in cart
        Optional<CartItem> existingItem;
        if (variant != null) {
            existingItem = cartItemRepository.findByCartAndProductAndVariant(cart, product, variant);
        } else {
            existingItem = cartItemRepository.findByCartAndProductAndVariantIsNull(cart, product);
        }

        int requestedQty = req.getQuantity();

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            int newQty = item.getQuantity() + requestedQty;
            if (newQty > availableStock) {
                throw new BadRequestException("Cannot add " + requestedQty + " more units. Maximum available stock is " + availableStock + ".");
            }
            item.setQuantity(newQty);
        } else {
            if (requestedQty > availableStock) {
                throw new BadRequestException("Requested quantity exceeds available stock (" + availableStock + ").");
            }
            CartItem newItem = new CartItem(cart, product, variant, requestedQty);
            cart.addItem(newItem);
        }

        Cart saved = cartRepository.save(cart);
        return CartDto.fromEntity(saved);
    }

    @Transactional
    public CartDto updateItemQuantity(User user, Long itemId, int quantity) {
        Cart cart = getOrCreateCart(user);

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found with id: " + itemId));

        int availableStock = item.getVariant() != null
                ? item.getVariant().getStockQuantity()
                : item.getProduct().getTotalStock();

        if (quantity > availableStock) {
            throw new BadRequestException("Requested quantity (" + quantity + ") exceeds available stock (" + availableStock + ").");
        }

        item.setQuantity(quantity);
        Cart saved = cartRepository.save(cart);
        return CartDto.fromEntity(saved);
    }

    @Transactional
    public CartDto removeItem(User user, Long itemId) {
        Cart cart = getOrCreateCart(user);

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found with id: " + itemId));

        cart.removeItem(item);
        Cart saved = cartRepository.save(cart);
        return CartDto.fromEntity(saved);
    }

    @Transactional
    public CartDto clearCart(User user) {
        Cart cart = getOrCreateCart(user);
        cart.clearItems();
        Cart saved = cartRepository.save(cart);
        return CartDto.fromEntity(saved);
    }
}
