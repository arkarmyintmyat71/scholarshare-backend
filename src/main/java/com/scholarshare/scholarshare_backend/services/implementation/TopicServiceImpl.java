package com.scholarshare.scholarshare_backend.services.implementation;

import com.scholarshare.scholarshare_backend.dto.requests.CommentRequest;
import com.scholarshare.scholarshare_backend.dto.requests.TopicRequest;
import com.scholarshare.scholarshare_backend.dto.responses.CommentResponse;
import com.scholarshare.scholarshare_backend.dto.responses.PageResponse;
import com.scholarshare.scholarshare_backend.dto.responses.TopicDetailResponse;
import com.scholarshare.scholarshare_backend.dto.responses.TopicResponse;
import com.scholarshare.scholarshare_backend.entities.Comment;
import com.scholarshare.scholarshare_backend.entities.Topic;
import com.scholarshare.scholarshare_backend.entities.User;
import com.scholarshare.scholarshare_backend.entities.enums.NotificationType;
import com.scholarshare.scholarshare_backend.entities.enums.RelatedEntityType;
import com.scholarshare.scholarshare_backend.exceptions.NotFoundException;
import com.scholarshare.scholarshare_backend.mappers.CommentMapper;
import com.scholarshare.scholarshare_backend.mappers.TopicMapper;
import com.scholarshare.scholarshare_backend.repositories.CommentRepo;
import com.scholarshare.scholarshare_backend.repositories.NotificationRepo;
import com.scholarshare.scholarshare_backend.repositories.TopicRepo;
import com.scholarshare.scholarshare_backend.securities.CurrentUser;
import com.scholarshare.scholarshare_backend.services.NotificationPublisher;
import com.scholarshare.scholarshare_backend.services.TopicService;
import com.scholarshare.scholarshare_backend.utils.Paging;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TopicServiceImpl implements TopicService {

    private final TopicRepo topicRepo;
    private final CommentRepo commentRepo;
    private final NotificationRepo notificationRepo;
    private final CurrentUser currentUser;
    private final NotificationPublisher notifications;
    private final TopicMapper topicMapper;
    private final CommentMapper commentMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TopicResponse> list(String q, int page, int size) {
        String text = Paging.clean(q);
        Pageable pageable = Paging.of(page, size);
        Page<Topic> topics = text == null
                ? topicRepo.findAllByOrderByCreatedAtDesc(pageable)
                : topicRepo.findByTitleContainingIgnoreCaseOrBodyContainingIgnoreCaseOrderByCreatedAtDesc(text, text, pageable);

        // One query for the comments of every topic on this page, then count them per topic.
        List<Long> topicIds = topics.getContent().stream().map(Topic::getId).toList();
        Map<Long, Long> commentCounts = commentRepo.findByTopicIdIn(topicIds).stream()
                .collect(Collectors.groupingBy(comment -> comment.getTopic().getId(), Collectors.counting()));

        List<TopicResponse> content = topics.getContent().stream()
                .map(topic -> topicMapper.toResponse(topic, commentCounts.getOrDefault(topic.getId(), 0L)))
                .toList();
        return PageResponse.from(topics, content);
    }

    @Override
    @Transactional(readOnly = true)
    public TopicDetailResponse get(Long id) {
        Topic topic = find(id);
        List<CommentResponse> comments = commentRepo.findByTopicIdOrderByCreatedAtAsc(id).stream()
                .map(commentMapper::toResponse)
                .toList();
        return new TopicDetailResponse(topicMapper.toResponse(topic, (long) comments.size()), comments);
    }

    @Override
    @Transactional
    public TopicResponse create(TopicRequest request) {
        Topic saved = topicRepo.save(Topic.builder()
                .title(request.title().trim())
                .body(request.body().trim())
                .createdBy(currentUser.require())
                .build());
        return topicMapper.toResponse(saved, 0L);   // a new topic has no comments yet
    }

    @Override
    @Transactional
    public CommentResponse addComment(Long topicId, CommentRequest request) {
        Topic topic = find(topicId);
        User author = currentUser.require();

        Comment comment = commentRepo.save(Comment.builder()
                .topic(topic)
                .body(request.body().trim())
                .createdBy(author)
                .build());

        // Tell the topic's creator, but not when they comment on their own topic.
        if (!topic.getCreatedBy().getId().equals(author.getId())) {
            notifications.toUser(topic.getCreatedBy(), NotificationType.NEW_COMMENT,
                    author.getName() + " commented on your topic \"" + topic.getTitle() + "\".",
                    RelatedEntityType.TOPIC, topic.getId());
        }

        return commentMapper.toResponse(comment);
    }

    @Override
    @Transactional
    public void deleteTopic(Long id) {
        Topic topic = find(id);
        commentRepo.deleteByTopicId(id);                                                      // comments first (foreign key)
        notificationRepo.deleteByRelatedEntityTypeAndRelatedEntityId(RelatedEntityType.TOPIC, id);   // no dead links in inboxes
        topicRepo.delete(topic);
    }

    @Override
    @Transactional
    public void deleteComment(Long id) {
        Comment comment = commentRepo.findById(id).orElseThrow(() -> new NotFoundException("Comment not found"));
        commentRepo.delete(comment);
    }

    private Topic find(Long id) {
        return topicRepo.findById(id).orElseThrow(() -> new NotFoundException("Topic not found"));
    }
}
