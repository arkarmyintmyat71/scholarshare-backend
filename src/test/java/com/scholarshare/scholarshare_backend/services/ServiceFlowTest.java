package com.scholarshare.scholarshare_backend.services;

import com.scholarshare.scholarshare_backend.dto.requests.CommentRequest;
import com.scholarshare.scholarshare_backend.dto.requests.ResearchRequest;
import com.scholarshare.scholarshare_backend.dto.requests.TopicRequest;
import com.scholarshare.scholarshare_backend.dto.responses.ResearchCommentResponse;
import com.scholarshare.scholarshare_backend.dto.responses.ResearchResponse;
import com.scholarshare.scholarshare_backend.entities.User;
import com.scholarshare.scholarshare_backend.entities.enums.AccountStatus;
import com.scholarshare.scholarshare_backend.entities.enums.Provider;
import com.scholarshare.scholarshare_backend.entities.enums.ResearchStatus;
import com.scholarshare.scholarshare_backend.entities.enums.Role;
import com.scholarshare.scholarshare_backend.exceptions.NotFoundException;
import com.scholarshare.scholarshare_backend.repositories.CategoryRepo;
import com.scholarshare.scholarshare_backend.repositories.NotificationRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchFileContentRepo;
import com.scholarshare.scholarshare_backend.repositories.UserRepo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Runs the main features end to end on the in-memory H2 database (each test is rolled back). */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ServiceFlowTest {

    @Autowired ResearchService researchService;
    @Autowired ResearchEngagementService engagementService;
    @Autowired BookmarkService bookmarkService;
    @Autowired TopicService topicService;
    @Autowired UserService userService;
    @Autowired CategoryService categoryService;
    @Autowired NotificationService notificationService;
    @Autowired UserRepo userRepo;
    @Autowired CategoryRepo categoryRepo;
    @Autowired NotificationRepo notificationRepo;
    @Autowired ResearchFileContentRepo contentRepo;

    User admin;
    User may;
    User aung;

    @BeforeEach
    void setUp() {
        admin = saveUser("Admin", "admin@uni.edu", Role.ADMIN);
        may = saveUser("May", "may@uni.edu", Role.STUDENT);
        aung = saveUser("Aung", "aung@uni.edu", Role.STUDENT);
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void researchLifecycle_uploadSearchApproveRateCommentLikeSaveDelete() {
        Long categoryId = categoryRepo.findByNameIgnoreCase("Data Science").orElseThrow().getId();

        signIn(may);
        ResearchResponse uploaded = researchService.upload(new ResearchRequest("Deep Learning Notes", "About neural nets",
                categoryId, null, null, 2025, pdf(), null, null));
        assertThat(uploaded.status()).isEqualTo(ResearchStatus.PENDING);
        assertThat(uploaded.categoryName()).isEqualTo("Data Science");
        assertThat(uploaded.uploadedByName()).isEqualTo("May");
        assertThat(contentRepo.findById(uploaded.id())).isPresent();
        assertThat(researchService.search("deep", null, null, 0, 9).content()).isEmpty();   // not public yet

        signIn(admin);
        assertThat(researchService.listPending()).extracting(ResearchResponse::id).contains(uploaded.id());
        researchService.approve(uploaded.id());

        signIn(aung);
        // Text search looks in title, description and category name; filters are optional.
        assertThat(researchService.search("NEURAL", null, null, 0, 9).content()).hasSize(1);
        assertThat(researchService.search("data sci", categoryId, 2025, 0, 9).content()).hasSize(1);
        assertThat(researchService.search(null, null, 1999, 0, 9).content()).isEmpty();
        assertThat(new String(researchService.download(uploaded.id()).data(), StandardCharsets.UTF_8)).startsWith("%PDF");

        engagementService.rate(uploaded.id(), 4);
        ResearchCommentResponse comment = engagementService.addComment(uploaded.id(), new CommentRequest(" Great work "));
        assertThat(comment.body()).isEqualTo("Great work");
        assertThat(comment.likeCount()).isZero();
        ResearchCommentResponse liked = engagementService.likeComment(comment.id());
        assertThat(liked.likeCount()).isEqualTo(1);
        assertThat(liked.likedByMe()).isTrue();
        bookmarkService.save(uploaded.id());
        assertThat(bookmarkService.ids()).containsExactly(uploaded.id());
        assertThat(bookmarkService.list()).extracting(ResearchResponse::id).containsExactly(uploaded.id());

        signIn(may);
        ResearchResponse details = researchService.get(uploaded.id());
        assertThat(details.ratingAverage()).isEqualTo(4.0);
        assertThat(details.ratingCount()).isEqualTo(1);
        assertThat(details.commentCount()).isEqualTo(1);
        List<ResearchCommentResponse> comments = engagementService.comments(uploaded.id());
        assertThat(comments).singleElement().satisfies(c -> {
            assertThat(c.likeCount()).isEqualTo(1);
            assertThat(c.likedByMe()).isFalse();   // Aung liked it, not May
        });
        assertThat(notificationService.unreadCount()).isEqualTo(2);   // approved + new comment
        notificationService.markAllRead();
        assertThat(notificationService.unreadCount()).isZero();

        // Deleting removes the research together with everything attached to it.
        researchService.delete(uploaded.id());
        assertThatThrownBy(() -> researchService.get(uploaded.id())).isInstanceOf(NotFoundException.class);
        assertThat(contentRepo.findById(uploaded.id())).isEmpty();
        assertThat(notificationRepo.findTop50ByRecipientIdOrderByCreatedAtDesc(may.getId())).isEmpty();
    }

    @Test
    void topics_listSearchAndCountComments() {
        signIn(may);
        Long topicId = topicService.create(new TopicRequest("Spring Boot help", "How do mappers work?")).id();
        topicService.create(new TopicRequest("Exam dates", "When is the exam?"));

        signIn(aung);
        topicService.addComment(topicId, new CommentRequest("Use MapStruct"));

        assertThat(topicService.list(null, 0, 10).content()).hasSize(2);
        assertThat(topicService.list("mappers", 0, 10).content()).singleElement()
                .satisfies(t -> assertThat(t.commentCount()).isEqualTo(1));
        assertThat(topicService.get(topicId).comments()).singleElement()
                .satisfies(c -> assertThat(c.createdByName()).isEqualTo("Aung"));
    }

    @Test
    void adminUserSearch_filtersByStatusAndText() {
        signIn(admin);
        userService.disable(aung.getId());

        assertThat(userService.search(null, "MAY", 0, 10).content()).singleElement()
                .satisfies(u -> assertThat(u.email()).isEqualTo("may@uni.edu"));
        assertThat(userService.search(AccountStatus.DISABLED, null, 0, 10).content()).singleElement()
                .satisfies(u -> assertThat(u.name()).isEqualTo("Aung"));
        assertThat(categoryService.list()).isNotEmpty();
    }

    // ------------------------------------------------------------------ helpers

    private User saveUser(String name, String email, Role role) {
        return userRepo.save(User.builder().name(name).email(email).passwordHash("x")
                .role(role).provider(Provider.LOCAL).accountStatus(AccountStatus.APPROVED).build());
    }

    private void signIn(User user) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                user.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))));
    }

    private static MockMultipartFile pdf() {
        return new MockMultipartFile("file", "notes.pdf", "application/pdf",
                "%PDF-1.4 test".getBytes(StandardCharsets.UTF_8));
    }
}
