package com.scholarshare.scholarshare_backend.mappers;

import com.scholarshare.scholarshare_backend.dto.responses.CommentResponse;
import com.scholarshare.scholarshare_backend.dto.responses.ResearchCommentResponse;
import com.scholarshare.scholarshare_backend.entities.Comment;
import com.scholarshare.scholarshare_backend.entities.ResearchComment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Comments under topics and under research cards. */
@Mapper(componentModel = "spring")
public interface CommentMapper {

    @Mapping(target = "topicId", source = "topic.id")
    @Mapping(target = "createdById", source = "createdBy.id")
    @Mapping(target = "createdByName", source = "createdBy.name")
    CommentResponse toResponse(Comment comment);

    @Mapping(target = "id", source = "comment.id")
    @Mapping(target = "researchId", source = "comment.researchFile.id")
    @Mapping(target = "createdById", source = "comment.createdBy.id")
    @Mapping(target = "createdByName", source = "comment.createdBy.name")
    @Mapping(target = "createdByPictureUrl", source = "comment.createdBy.pictureUrl")
    ResearchCommentResponse toResponse(ResearchComment comment, Long likeCount, Boolean likedByMe);
}
