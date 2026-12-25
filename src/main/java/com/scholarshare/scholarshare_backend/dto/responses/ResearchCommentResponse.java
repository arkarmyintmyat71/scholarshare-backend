package com.scholarshare.scholarshare_backend.dto.responses;

import java.time.Instant;

/** A comment under a research card, with its own Like count and whether the caller liked it. */
public record ResearchCommentResponse(
        Long id,
        Long researchId,
        String body,
        Long createdById,
        String createdByName,
        String createdByPictureUrl,
        Instant createdAt,
        Long likeCount,
        Boolean likedByMe
) {
}
