package com.scholarshare.scholarshare_backend.mappers;

import com.scholarshare.scholarshare_backend.dto.responses.ImageDownload;
import com.scholarshare.scholarshare_backend.entities.CategoryImage;
import com.scholarshare.scholarshare_backend.entities.ResearchImage;
import com.scholarshare.scholarshare_backend.entities.UserAvatar;
import org.mapstruct.Mapper;

/** Turns any stored photo into the bytes + content type the browser needs. */
@Mapper(componentModel = "spring")
public interface ImageMapper {

    ImageDownload toDownload(UserAvatar avatar);

    ImageDownload toDownload(CategoryImage image);

    ImageDownload toDownload(ResearchImage image);
}
