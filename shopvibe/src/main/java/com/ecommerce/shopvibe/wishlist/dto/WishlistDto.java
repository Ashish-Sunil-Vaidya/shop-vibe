package com.ecommerce.shopvibe.wishlist.dto;

import com.ecommerce.shopvibe.wishlist.model.Wishlist;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class WishlistDto {

    private Long id;
    private List<WishlistItemDto> items = new ArrayList<>();
    private int totalItems;

    public WishlistDto() {
    }

    public static WishlistDto fromEntity(Wishlist wishlist) {
        if (wishlist == null) return new WishlistDto();
        WishlistDto dto = new WishlistDto();
        dto.setId(wishlist.getId());
        if (wishlist.getItems() != null) {
            dto.setItems(wishlist.getItems().stream()
                    .map(WishlistItemDto::fromEntity)
                    .collect(Collectors.toList()));
            dto.setTotalItems(wishlist.getItems().size());
        }
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public List<WishlistItemDto> getItems() {
        return items;
    }

    public void setItems(List<WishlistItemDto> items) {
        this.items = items;
    }

    public int getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }
}
