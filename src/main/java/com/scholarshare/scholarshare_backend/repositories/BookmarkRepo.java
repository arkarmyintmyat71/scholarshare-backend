package com.scholarshare.scholarshare_backend.repositories;

import com.scholarshare.scholarshare_backend.entities.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookmarkRepo extends JpaRepository<Bookmark, Long> {

    boolean existsByUserIdAndResearchFileId(Long userId, Long researchFileId);

    List<Bookmark> findByUserId(Long userId);

    void deleteByUserIdAndResearchFileId(Long userId, Long researchFileId);

    void deleteByResearchFileId(Long researchFileId);
}
