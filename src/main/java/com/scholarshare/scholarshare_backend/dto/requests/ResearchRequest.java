package com.scholarshare.scholarshare_backend.dto.requests;

import org.springframework.web.multipart.MultipartFile;

/**
 * The upload / edit form (multipart/form-data). The category is EITHER an existing categoryId OR, when the
 * student chose "Other", a typed newCategoryName with an optional categoryImage.
 * The fields are checked in ResearchServiceImpl so the student gets one clear message per problem.
 */
public record ResearchRequest(
        String title,
        String description,
        Long categoryId,
        String newCategoryName,
        MultipartFile categoryImage,
        Integer academicYear,
        MultipartFile file,          // required on upload, optional on edit (empty = keep the current file)
        MultipartFile image,         // optional cover picture
        Boolean removeImage          // edit only: true deletes the cover picture
) {
}
