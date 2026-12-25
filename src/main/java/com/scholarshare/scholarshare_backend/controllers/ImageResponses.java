package com.scholarshare.scholarshare_backend.controllers;

import com.scholarshare.scholarshare_backend.dto.responses.ImageDownload;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.time.Duration;

/** Builds the HTTP answer for a stored photo (profile, category or research cover). */
final class ImageResponses {

    private ImageResponses() {
    }

    /** Cached for 30 days: the "?v=" in the photo URL changes whenever the photo is replaced. */
    static ResponseEntity<byte[]> of(ImageDownload image) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(image.data());
    }
}
