package com.scholarshare.scholarshare_backend.services.implementation;

import com.scholarshare.scholarshare_backend.dto.requests.CommentRequest;
import com.scholarshare.scholarshare_backend.dto.responses.MyRatingResponse;
import com.scholarshare.scholarshare_backend.dto.responses.ResearchCommentResponse;
import com.scholarshare.scholarshare_backend.entities.ResearchComment;
import com.scholarshare.scholarshare_backend.entities.ResearchCommentLike;
import com.scholarshare.scholarshare_backend.entities.ResearchFile;
import com.scholarshare.scholarshare_backend.entities.ResearchRating;
import com.scholarshare.scholarshare_backend.entities.User;
import com.scholarshare.scholarshare_backend.entities.enums.NotificationType;
import com.scholarshare.scholarshare_backend.entities.enums.RelatedEntityType;
import com.scholarshare.scholarshare_backend.entities.enums.ResearchStatus;
import com.scholarshare.scholarshare_backend.exceptions.ApiException;
import com.scholarshare.scholarshare_backend.exceptions.NotFoundException;
import com.scholarshare.scholarshare_backend.mappers.CommentMapper;
import com.scholarshare.scholarshare_backend.mappers.RatingMapper;
import com.scholarshare.scholarshare_backend.repositories.ResearchCommentLikeRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchCommentRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchFileRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchRatingRepo;
import com.scholarshare.scholarshare_backend.securities.CurrentUser;
import com.scholarshare.scholarshare_backend.services.NotificationPublisher;
import com.scholarshare.scholarshare_backend.services.ResearchEngagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResearchEngagementServiceImpl implements ResearchEngagementService {

    private final ResearchRatingRepo ratingRepo;
    private final ResearchCommentRepo commentRepo;
    private final ResearchCommentLikeRepo commentLikeRepo;
    private final ResearchFileRepo researchRepo;
    private final CurrentUser currentUser;
    private final NotificationPublisher notifications;
    private final RatingMapper ratingMapper;
    private final CommentMapper commentMapper;

    // ------------------------------------------------------------------ ratings

    @Override
    @Transactional(readOnly = true)
    public List<MyRatingResponse> myRatings() {
        return ratingMapper.toResponses(ratingRepo.findByUserId(currentUser.require().getId()));
    }

    @Override
    @Transactional
    public void rate(Long researchId, int stars) {
        if (stars < 1 || stars > 5) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Rating must be between 1 and 5");
        }
        User user = currentUser.require();
        ResearchFile research = requireApproved(researchId);
        ratingRepo.findByUserIdAndResearchFileId(user.getId(), researchId).ifPresentOrElse(
                existing -> existing.setStars(stars),            // changing your mind replaces the rating
                () -> ratingRepo.save(ResearchRating.builder()
                        .user(user)
                        .researchFile(research)
                        .stars(stars)
                        .build()));
    }

    @Override
    @Transactional
    public void removeRating(Long researchId) {
        ratingRepo.deleteByUserIdAndResearchFileId(currentUser.require().getId(), researchId);
    }

    // ------------------------------------------------------------------ comments

    @Override
    @Transactional(readOnly = true)
    public List<ResearchCommentResponse> comments(Long researchId) {
        requireApproved(researchId);
        Long userId = currentUser.require().getId();

        // One query for all likes on this research's comments, then count them per comment.
        List<ResearchCommentLike> likes = commentLikeRepo.findByCommentResearchFileId(researchId);
        Map<Long, Long> likeCounts = likes.stream()
                .collect(Collectors.groupingBy(like -> like.getComment().getId(), Collectors.counting()));
        Set<Long> likedByMe = likes.stream()
                .filter(like -> like.getUser().getId().equals(userId))
                .map(like -> like.getComment().getId())
                .collect(Collectors.toSet());

        return commentRepo.findByResearchFileIdOrderByCreatedAtAsc(researchId).stream()
                .map(comment -> commentMapper.toResponse(comment,
                        likeCounts.getOrDefault(comment.getId(), 0L),
                        likedByMe.contains(comment.getId())))
                .toList();
    }

    @Override
    @Transactional
    public ResearchCommentResponse addComment(Long researchId, CommentRequest request) {
        User author = currentUser.require();
        ResearchFile research = requireApproved(researchId);

        ResearchComment comment = commentRepo.save(ResearchComment.builder()
                .researchFile(research)
                .body(request.body().trim())
                .createdBy(author)
                .build());

        // Tell the uploader, but not when they comment on their own research.
        User uploader = research.getUploadedBy();
        if (!uploader.getId().equals(author.getId())) {
            notifications.toUser(uploader, NotificationType.NEW_COMMENT,
                    author.getName() + " commented on your research \"" + research.getTitle() + "\".",
                    RelatedEntityType.RESEARCH_FILE, researchId);
        }

        return commentMapper.toResponse(comment, 0L, false);   // a new comment has no likes yet
    }

    @Override
    @Transactional
    public ResearchCommentResponse likeComment(Long commentId) {
        User user = currentUser.require();
        ResearchComment comment = findComment(commentId);
        requireApproved(comment.getResearchFile().getId());
        if (!commentLikeRepo.existsByUserIdAndCommentId(user.getId(), commentId)) {   // liking twice is harmless
            commentLikeRepo.save(ResearchCommentLike.builder().user(user).comment(comment).build());
        }
        return toResponse(comment, user);
    }

    @Override
    @Transactional
    public ResearchCommentResponse unlikeComment(Long commentId) {
        User user = currentUser.require();
        ResearchComment comment = findComment(commentId);
        commentLikeRepo.deleteByUserIdAndCommentId(user.getId(), commentId);
        return toResponse(comment, user);
    }

    @Override
    @Transactional
    public void deleteComment(Long commentId) {
        ResearchComment comment = findComment(commentId);
        commentLikeRepo.deleteByCommentId(commentId);
        commentRepo.delete(comment);
    }

    // ------------------------------------------------------------------ helpers

    /** Only published research can be rated or discussed. */
    private ResearchFile requireApproved(Long researchId) {
        return researchRepo.findById(researchId)
                .filter(research -> research.getStatus() == ResearchStatus.APPROVED)
                .orElseThrow(() -> new NotFoundException("Research not found"));
    }

    private ResearchComment findComment(Long commentId) {
        return commentRepo.findById(commentId).orElseThrow(() -> new NotFoundException("Comment not found"));
    }

    /** One comment with its current like count and whether this user liked it. */
    private ResearchCommentResponse toResponse(ResearchComment comment, User user) {
        return commentMapper.toResponse(comment,
                commentLikeRepo.countByCommentId(comment.getId()),
                commentLikeRepo.existsByUserIdAndCommentId(user.getId(), comment.getId()));
    }
}
