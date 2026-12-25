package com.scholarshare.scholarshare_backend.mappers;

import com.scholarshare.scholarshare_backend.dto.responses.CategoryResponse;
import com.scholarshare.scholarshare_backend.entities.Category;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    /** researchCount = number of APPROVED research files in the category. */
    CategoryResponse toResponse(Category category, Long researchCount);
}
