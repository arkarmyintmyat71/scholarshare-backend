package com.scholarshare.scholarshare_backend.mappers;

import com.scholarshare.scholarshare_backend.dto.responses.FileDownload;
import com.scholarshare.scholarshare_backend.dto.responses.ResearchResponse;
import com.scholarshare.scholarshare_backend.entities.ResearchFile;
import com.scholarshare.scholarshare_backend.entities.ResearchFileContent;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ResearchMapper {

    /** The rating and comment numbers are counted by the service and passed in. */
    @Mapping(target = "id", source = "research.id")
    @Mapping(target = "categoryId", source = "research.category.id")
    @Mapping(target = "categoryName", source = "research.category.name")
    @Mapping(target = "categoryImageUrl", source = "research.category.imageUrl")
    @Mapping(target = "uploadedById", source = "research.uploadedBy.id")
    @Mapping(target = "uploadedByName", source = "research.uploadedBy.name")
    ResearchResponse toResponse(ResearchFile research, Double ratingAverage, Long ratingCount, Long commentCount);

    @Mapping(target = "data", source = "content.data")
    FileDownload toDownload(ResearchFile research, ResearchFileContent content);
}
