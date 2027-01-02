package org.taskhub.security.dto;


public record LoginResponseDto(
        String token,

        String tokenType,

        long expiresIn
) {
}
