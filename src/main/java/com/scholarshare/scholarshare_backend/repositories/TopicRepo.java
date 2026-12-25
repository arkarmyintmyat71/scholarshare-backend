package com.scholarshare.scholarshare_backend.repositories;

import com.scholarshare.scholarshare_backend.entities.Topic;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TopicRepo extends JpaRepository<Topic, Long> {

    @EntityGraph(attributePaths = "createdBy")
    Page<Topic> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /** Search in title or body, newest first. */
    @EntityGraph(attributePaths = "createdBy")
    Page<Topic> findByTitleContainingIgnoreCaseOrBodyContainingIgnoreCaseOrderByCreatedAtDesc(
            String title, String body, Pageable pageable);
}
