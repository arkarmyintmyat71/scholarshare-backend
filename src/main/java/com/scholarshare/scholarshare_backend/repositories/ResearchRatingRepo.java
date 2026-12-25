package com.scholarshare.scholarshare_backend.repositories;

import com.scholarshare.scholarshare_backend.entities.ResearchRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ResearchRatingRepo extends JpaRepository<ResearchRating, Long> {

    Optional<ResearchRating> findByUserIdAndResearchFileId(Long userId, Long researchFileId);

    List<ResearchRating> findByUserId(Long userId);

    List<ResearchRating> findByResearchFileIdIn(Collection<Long> researchFileIds);

    void deleteByUserIdAndResearchFileId(Long userId, Long researchFileId);

    void deleteByResearchFileId(Long researchFileId);
}
