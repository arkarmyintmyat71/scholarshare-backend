package com.scholarshare.scholarshare_backend.services.implementation;

import com.scholarshare.scholarshare_backend.dto.requests.ResearchRequest;
import com.scholarshare.scholarshare_backend.dto.requests.ReviewRequest;
import com.scholarshare.scholarshare_backend.dto.responses.FileDownload;
import com.scholarshare.scholarshare_backend.dto.responses.ImageDownload;
import com.scholarshare.scholarshare_backend.dto.responses.PageResponse;
import com.scholarshare.scholarshare_backend.dto.responses.ResearchResponse;
import com.scholarshare.scholarshare_backend.entities.Category;
import com.scholarshare.scholarshare_backend.entities.ResearchFile;
import com.scholarshare.scholarshare_backend.entities.ResearchFileContent;
import com.scholarshare.scholarshare_backend.entities.ResearchImage;
import com.scholarshare.scholarshare_backend.entities.User;
import com.scholarshare.scholarshare_backend.entities.enums.NotificationType;
import com.scholarshare.scholarshare_backend.entities.enums.RelatedEntityType;
import com.scholarshare.scholarshare_backend.entities.enums.ResearchStatus;
import com.scholarshare.scholarshare_backend.entities.enums.Role;
import com.scholarshare.scholarshare_backend.exceptions.ApiException;
import com.scholarshare.scholarshare_backend.exceptions.NotFoundException;
import com.scholarshare.scholarshare_backend.mappers.ImageMapper;
import com.scholarshare.scholarshare_backend.mappers.ResearchMapper;
import com.scholarshare.scholarshare_backend.repositories.BookmarkRepo;
import com.scholarshare.scholarshare_backend.repositories.CategoryRepo;
import com.scholarshare.scholarshare_backend.repositories.NotificationRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchCommentLikeRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchCommentRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchFileContentRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchFileRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchImageRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchRatingRepo;
import com.scholarshare.scholarshare_backend.securities.CurrentUser;
import com.scholarshare.scholarshare_backend.services.CategoryService;
import com.scholarshare.scholarshare_backend.services.NotificationPublisher;
import com.scholarshare.scholarshare_backend.services.ResearchService;
import com.scholarshare.scholarshare_backend.utils.ImageValidator;
import com.scholarshare.scholarshare_backend.utils.Paging;
import com.scholarshare.scholarshare_backend.utils.UploadValidator;
import com.scholarshare.scholarshare_backend.utils.UploadValidator.ValidatedFile;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ResearchServiceImpl implements ResearchService {

    private static final int MIN_YEAR = 1990;

    private final ResearchFileRepo researchRepo;
    private final ResearchFileContentRepo contentRepo;
    private final ResearchImageRepo imageRepo;
    private final CategoryRepo categoryRepo;
    private final ResearchRatingRepo ratingRepo;
    private final ResearchCommentRepo commentRepo;
    private final ResearchCommentLikeRepo commentLikeRepo;
    private final BookmarkRepo bookmarkRepo;
    private final NotificationRepo notificationRepo;
    private final CategoryService categoryService;
    private final NotificationPublisher notifications;
    private final CurrentUser currentUser;
    private final ResearchResponseBuilder responseBuilder;
    private final ResearchMapper researchMapper;
    private final ImageMapper imageMapper;

    // ------------------------------------------------------------------ public reads

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ResearchResponse> search(String q, Long categoryId, Integer year, int page, int size) {
        Page<ResearchFile> result = researchRepo.findAll(
                approvedMatching(q, categoryId, year),
                Paging.of(page, size, Sort.by(Sort.Direction.DESC, "uploadedAt")));
        return PageResponse.from(result, responseBuilder.build(result.getContent()));
    }

    @Override
    @Transactional(readOnly = true)
    public ResearchResponse get(Long id) {
        return responseBuilder.build(findVisible(id));
    }

    @Override
    @Transactional(readOnly = true)
    public FileDownload download(Long id) {
        ResearchFile research = findVisible(id);   // same visibility rules as the detail page
        ResearchFileContent content = contentRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Research not found"));
        return researchMapper.toDownload(research, content);
    }

    @Override
    @Transactional(readOnly = true)
    public ImageDownload image(Long id) {
        return imageRepo.findById(id)
                .map(imageMapper::toDownload)
                .orElseThrow(() -> new NotFoundException("Picture not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResearchResponse> mine() {
        return responseBuilder.build(researchRepo.findByUploadedByIdOrderByUploadedAtDesc(currentUser.require().getId()));
    }

    // ------------------------------------------------------------------ upload / edit / delete

    @Override
    @Transactional
    public ResearchResponse upload(ResearchRequest form) {
        User uploader = currentUser.require();
        ResearchFile research = ResearchFile.builder().uploadedBy(uploader).build();
        fillDetails(research, form);
        ValidatedFile file = UploadValidator.validate(form.file());   // a new research always needs a file
        ImageValidator.ValidatedImage cover = isEmpty(form.image()) ? null : ImageValidator.validate(form.image());

        setFileInfo(research, file);
        research.setStatus(ResearchStatus.PENDING);                   // hidden until an admin approves
        researchRepo.save(research);
        saveFile(research, file);
        if (cover != null) {
            saveImage(research, cover);
        }

        notifications.toAdmins(NotificationType.FILE_SUBMITTED,
                uploader.getName() + " submitted \"" + research.getTitle() + "\" for review.",
                RelatedEntityType.RESEARCH_FILE, research.getId());
        return responseBuilder.build(research);
    }

    @Override
    @Transactional
    public ResearchResponse update(Long id, ResearchRequest form) {
        User user = currentUser.require();
        ResearchFile research = find(id);
        // Someone else's file answers "not found", exactly like a hidden file.
        if (!research.getUploadedBy().getId().equals(user.getId())) {
            throw new NotFoundException("Research not found");
        }
        fillDetails(research, form);
        ValidatedFile file = isEmpty(form.file()) ? null : UploadValidator.validate(form.file());   // empty = keep the old file
        ImageValidator.ValidatedImage cover = isEmpty(form.image()) ? null : ImageValidator.validate(form.image());

        if (file != null) {
            setFileInfo(research, file);
            saveFile(research, file);
        }
        if (cover != null) {
            saveImage(research, cover);
        } else if (Boolean.TRUE.equals(form.removeImage())) {
            imageRepo.deleteById(id);
            research.setImageUrl(null);
        }
        // An edited file must be checked again before it is public.
        research.setStatus(ResearchStatus.PENDING);
        research.setReviewedBy(null);
        research.setReviewedAt(null);

        notifications.toAdmins(NotificationType.FILE_SUBMITTED,
                user.getName() + " updated \"" + research.getTitle() + "\" and sent it for review again.",
                RelatedEntityType.RESEARCH_FILE, id);
        return responseBuilder.build(research);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        User user = currentUser.require();
        ResearchFile research = find(id);
        if (user.getRole() != Role.ADMIN && !research.getUploadedBy().getId().equals(user.getId())) {
            throw new NotFoundException("Research not found");
        }
        // Children first, because of the foreign keys.
        commentLikeRepo.deleteByCommentResearchFileId(id);
        commentRepo.deleteByResearchFileId(id);
        ratingRepo.deleteByResearchFileId(id);
        bookmarkRepo.deleteByResearchFileId(id);
        notificationRepo.deleteByRelatedEntityTypeAndRelatedEntityId(RelatedEntityType.RESEARCH_FILE, id);
        imageRepo.deleteById(id);
        contentRepo.deleteById(id);
        researchRepo.delete(research);
    }

    // ------------------------------------------------------------------ admin

    @Override
    @Transactional(readOnly = true)
    public List<ResearchResponse> listPending() {
        return responseBuilder.build(researchRepo.findByStatusOrderByUploadedAtAsc(ResearchStatus.PENDING));
    }

    @Override
    @Transactional
    public ResearchResponse approve(Long id) {
        ResearchFile research = review(id, ResearchStatus.APPROVED);
        notifications.toUser(research.getUploadedBy(), NotificationType.FILE_RESULT,
                "Your file \"" + research.getTitle() + "\" was approved and is now published.",
                RelatedEntityType.RESEARCH_FILE, id);
        return responseBuilder.build(research);
    }

    @Override
    @Transactional
    public ResearchResponse reject(Long id, ReviewRequest request) {
        ResearchFile research = review(id, ResearchStatus.REJECTED);
        String reason = request == null || request.reason() == null || request.reason().isBlank()
                ? "" : " Reason: " + request.reason().trim();
        notifications.toUser(research.getUploadedBy(), NotificationType.FILE_RESULT,
                "Your file \"" + research.getTitle() + "\" was not approved." + reason,
                RelatedEntityType.RESEARCH_FILE, id);
        return responseBuilder.build(research);
    }

    // ------------------------------------------------------------------ helpers

    private ResearchFile find(Long id) {
        return researchRepo.findById(id).orElseThrow(() -> new NotFoundException("Research not found"));
    }

    /** APPROVED research is visible to everyone; other research only to its uploader and admins. */
    private ResearchFile findVisible(Long id) {
        ResearchFile research = find(id);
        if (research.getStatus() == ResearchStatus.APPROVED) {
            return research;
        }
        boolean allowed = currentUser.find()
                .map(user -> user.getRole() == Role.ADMIN || user.getId().equals(research.getUploadedBy().getId()))
                .orElse(false);
        if (!allowed) {
            throw new NotFoundException("Research not found");   // hidden files are not revealed
        }
        return research;
    }

    /** Moves a PENDING file to APPROVED or REJECTED. */
    private ResearchFile review(Long id, ResearchStatus result) {
        ResearchFile research = find(id);
        if (research.getStatus() != ResearchStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "This file has already been reviewed");
        }
        research.setStatus(result);
        research.setReviewedBy(currentUser.require());
        research.setReviewedAt(Instant.now());
        return research;
    }

    /**
     * Filter for the public search: only APPROVED files, plus the optional category, year and text
     * (the text is searched in the title, the description and the category name).
     */
    private static Specification<ResearchFile> approvedMatching(String q, Long categoryId, Integer year) {
        String pattern = Paging.likePattern(q);
        return (root, query, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            filters.add(cb.equal(root.get("status"), ResearchStatus.APPROVED));
            if (categoryId != null) {
                filters.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (year != null) {
                filters.add(cb.equal(root.get("academicYear"), year));
            }
            if (pattern != null) {
                filters.add(cb.or(
                        cb.like(cb.lower(root.<String>get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("description")), pattern, '\\'),
                        cb.like(cb.lower(root.get("category").<String>get("name")), pattern, '\\')));
            }
            return cb.and(filters.toArray(Predicate[]::new));
        };
    }

    private Category resolveCategory(Long categoryId, String newCategoryName, MultipartFile categoryImage) {
        if (newCategoryName != null && !newCategoryName.isBlank()) {       // the student chose "Other"
            return categoryService.findOrCreate(newCategoryName, categoryImage);
        }
        if (categoryId == null) {
            throw bad("Category is required.");
        }
        return categoryRepo.findById(categoryId).orElseThrow(() -> bad("Category not found."));
    }

    /** Checks the title, description, year and category from the form and copies them onto the research. */
    private void fillDetails(ResearchFile research, ResearchRequest form) {
        research.setTitle(required(form.title(), "Title", 255));
        research.setDescription(required(form.description(), "Description", 1000));
        checkYear(form.academicYear());
        research.setAcademicYear(form.academicYear());
        research.setCategory(resolveCategory(form.categoryId(), form.newCategoryName(), form.categoryImage()));
    }

    private static void setFileInfo(ResearchFile research, ValidatedFile file) {
        research.setFileName(file.fileName());
        research.setContentType(file.contentType());
        research.setFileSize((long) file.data().length);
    }

    private static boolean isEmpty(MultipartFile file) {
        return file == null || file.isEmpty();
    }

    /** Stores (or replaces) the document bytes. */
    private void saveFile(ResearchFile research, ValidatedFile file) {
        ResearchFileContent content = contentRepo.findById(research.getId())
                .orElseGet(() -> ResearchFileContent.builder().researchFile(research).build());
        content.setData(file.data());
        contentRepo.save(content);
    }

    /** Stores (or replaces) the cover picture. The "?v=" changes every time so browsers load the new one. */
    private void saveImage(ResearchFile research, ImageValidator.ValidatedImage picture) {
        ResearchImage cover = imageRepo.findById(research.getId())
                .orElseGet(() -> ResearchImage.builder().researchFile(research).build());
        cover.setContentType(picture.contentType());
        cover.setData(picture.data());
        imageRepo.save(cover);
        research.setImageUrl("/research/" + research.getId() + "/image?v=" + System.currentTimeMillis());
    }

    private static void checkYear(Integer academicYear) {
        int maxYear = Year.now().getValue() + 1;
        if (academicYear == null || academicYear < MIN_YEAR || academicYear > maxYear) {
            throw bad("Academic year must be between " + MIN_YEAR + " and " + maxYear + ".");
        }
    }

    private static String required(String value, String label, int max) {
        if (value == null || value.isBlank()) {
            throw bad(label + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw bad(label + " must be at most " + max + " characters.");
        }
        return trimmed;
    }

    private static ApiException bad(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
}
