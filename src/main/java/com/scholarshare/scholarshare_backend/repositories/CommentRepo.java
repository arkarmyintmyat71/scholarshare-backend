package com.scholarshare.scholarshare_backend.repositories;

import com.scholarshare.scholarshare_backend.entities.Comment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface CommentRepo extends JpaRepository<Comment, Long> {

    /** Oldest first, with each author loaded in the same query. */
    @EntityGraph(attributePaths = "createdBy")
    List<Comment> findByTopicIdOrderByCreatedAtAsc(Long topicId);

    List<Comment> findByTopicIdIn(Collection<Long> topicIds);

    void deleteByTopicId(Long topicId);
}
