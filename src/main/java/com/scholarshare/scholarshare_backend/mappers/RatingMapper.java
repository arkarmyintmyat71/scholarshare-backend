package com.scholarshare.scholarshare_backend.mappers;

import com.scholarshare.scholarshare_backend.dto.responses.MyRatingResponse;
import com.scholarshare.scholarshare_backend.entities.ResearchRating;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface RatingMapper {

    @Mapping(target = "researchId", source = "researchFile.id")
    @Mapping(target = "rating", source = "stars")
    MyRatingResponse toResponse(ResearchRating rating);

    List<MyRatingResponse> toResponses(List<ResearchRating> ratings);
}
