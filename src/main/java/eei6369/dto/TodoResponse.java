package eei6369.dto;

import java.time.LocalDateTime;

public record TodoResponse(
        Long id,
        String title,
        String description,
        boolean completed,
        Long userId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
