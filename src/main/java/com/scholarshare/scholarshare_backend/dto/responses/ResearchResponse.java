package com.scholarshare.scholarshare_backend.dto.responses;

import com.scholarshare.scholarshare_backend.entities.enums.ResearchStatus;

import java.time.Instant;

/** Everything about a research file except the file bytes (built by ResearchMapper). */
public record ResearchResponse(
        Long id,
        String title,
        String description,
        Long categoryId,
        String categoryName,
        String categoryImageUrl,
        String imageUrl,
        Integer academicYear,
        ResearchStatus status,
        String fileName,
        String contentType,
        Long fileSize,
        Long uploadedById,
        String uploadedByName,
        Instant uploadedAt,
        Instant reviewedAt,
        Double ratingAverage,
        Long ratingCount,
        Long commentCount
) {
}
