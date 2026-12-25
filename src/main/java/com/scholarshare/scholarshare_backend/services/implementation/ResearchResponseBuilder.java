package com.scholarshare.scholarshare_backend.services.implementation;

import com.scholarshare.scholarshare_backend.dto.responses.ResearchResponse;
import com.scholarshare.scholarshare_backend.entities.ResearchFile;
import com.scholarshare.scholarshare_backend.entities.ResearchRating;
import com.scholarshare.scholarshare_backend.mappers.ResearchMapper;
import com.scholarshare.scholarshare_backend.repositories.ResearchCommentRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchRatingRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns research entities into API responses, adding the rating average, rating count and comment count.
 * For a list it reads all ratings and comments with 2 queries in total (not 2 queries per research).
 */
@Component
@RequiredArgsConstructor
public class ResearchResponseBuilder {

    private final ResearchRatingRepo ratingRepo;
    private final ResearchCommentRepo commentRepo;
    private final ResearchMapper researchMapper;

    public ResearchResponse build(ResearchFile research) {
        return build(List.of(research)).getFirst();
    }

    public List<ResearchResponse> build(List<ResearchFile> researches) {
        if (researches.isEmpty()) {
            return List.of();
        }
        List<Long> ids = researches.stream().map(ResearchFile::getId).toList();

        Map<Long, List<Integer>> starsByResearch = ratingRepo.findByResearchFileIdIn(ids).stream()
                .collect(Collectors.groupingBy(rating -> rating.getResearchFile().getId(),
                        Collectors.mapping(ResearchRating::getStars, Collectors.toList())));

        Map<Long, Long> commentsByResearch = commentRepo.findByResearchFileIdIn(ids).stream()
                .collect(Collectors.groupingBy(comment -> comment.getResearchFile().getId(), Collectors.counting()));

        return researches.stream()
                .map(research -> {
                    List<Integer> stars = starsByResearch.getOrDefault(research.getId(), List.of());
                    Double average = stars.isEmpty() ? null
                            : stars.stream().mapToInt(Integer::intValue).average().orElse(0);
                    return researchMapper.toResponse(research, average, (long) stars.size(),
                            commentsByResearch.getOrDefault(research.getId(), 0L));
                })
                .toList();
    }
}
