package com.scholarshare.scholarshare_backend.repositories;

import com.scholarshare.scholarshare_backend.entities.ResearchComment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ResearchCommentRepo extends JpaRepository<ResearchComment, Long> {

    /** Oldest first (the React app re-sorts), with each author loaded in the same query. */
    @EntityGraph(attributePaths = "createdBy")
    List<ResearchComment> findByResearchFileIdOrderByCreatedAtAsc(Long researchFileId);

    List<ResearchComment> findByResearchFileIdIn(Collection<Long> researchFileIds);

    void deleteByResearchFileId(Long researchFileId);
}
