package com.scholarshare.scholarshare_backend.repositories;

import com.scholarshare.scholarshare_backend.entities.ResearchFile;
import com.scholarshare.scholarshare_backend.entities.enums.ResearchStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ResearchFileRepo extends JpaRepository<ResearchFile, Long>, JpaSpecificationExecutor<ResearchFile> {

    // Every list loads the category and the uploader in the same query (no extra query per row).

    /** Public search; the filters are built in ResearchServiceImpl. */
    @Override
    @EntityGraph(attributePaths = {"category", "uploadedBy"})
    Page<ResearchFile> findAll(Specification<ResearchFile> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "uploadedBy"})
    List<ResearchFile> findByUploadedByIdOrderByUploadedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"category", "uploadedBy"})
    List<ResearchFile> findByStatusOrderByUploadedAtAsc(ResearchStatus status);

    @EntityGraph(attributePaths = {"category", "uploadedBy"})
    List<ResearchFile> findByIdInAndStatusOrderByUploadedAtDesc(Collection<Long> ids, ResearchStatus status);

    boolean existsByIdAndStatus(Long id, ResearchStatus status);

    boolean existsByCategoryId(Long categoryId);

    long countByStatus(ResearchStatus status);

    long countByCategoryIdAndStatus(Long categoryId, ResearchStatus status);
}
