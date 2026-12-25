package com.scholarshare.scholarshare_backend.repositories;

import com.scholarshare.scholarshare_backend.entities.ResearchCommentLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResearchCommentLikeRepo extends JpaRepository<ResearchCommentLike, Long> {

    boolean existsByUserIdAndCommentId(Long userId, Long commentId);

    long countByCommentId(Long commentId);

    /** Every like on every comment of one research. */
    List<ResearchCommentLike> findByCommentResearchFileId(Long researchFileId);

    void deleteByUserIdAndCommentId(Long userId, Long commentId);

    void deleteByCommentId(Long commentId);

    void deleteByCommentResearchFileId(Long researchFileId);
}
