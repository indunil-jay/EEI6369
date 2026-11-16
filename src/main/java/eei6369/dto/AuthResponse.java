package eei6369.dto;

public record AuthResponse(
        Long userId,
        String email,
        String message
) {}
