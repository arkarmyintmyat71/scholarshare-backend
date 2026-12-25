package com.scholarshare.scholarshare_backend.mappers;

import com.scholarshare.scholarshare_backend.dto.responses.TopicResponse;
import com.scholarshare.scholarshare_backend.entities.Topic;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TopicMapper {

    @Mapping(target = "id", source = "topic.id")
    @Mapping(target = "createdById", source = "topic.createdBy.id")
    @Mapping(target = "createdByName", source = "topic.createdBy.name")
    TopicResponse toResponse(Topic topic, Long commentCount);
}
