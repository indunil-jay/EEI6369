package eei6369.dto;

import java.time.LocalDateTime;

public record StudentResponse(
        Long id,
        String registrationNumber,
        String fullName,
        String email,
        String programme,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
