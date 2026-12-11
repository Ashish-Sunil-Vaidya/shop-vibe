package com.ecommerce.shopvibe.auth.dto;

public record GoogleTokenPayload(
        String sub,
        String email,
        boolean emailVerified,
        String name,
        String picture
) {
}
