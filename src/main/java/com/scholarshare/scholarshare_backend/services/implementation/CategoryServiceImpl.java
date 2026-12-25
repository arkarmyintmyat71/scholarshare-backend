package com.scholarshare.scholarshare_backend.services.implementation;

import com.scholarshare.scholarshare_backend.dto.requests.CategoryRequest;
import com.scholarshare.scholarshare_backend.dto.responses.CategoryResponse;
import com.scholarshare.scholarshare_backend.dto.responses.ImageDownload;
import com.scholarshare.scholarshare_backend.entities.Category;
import com.scholarshare.scholarshare_backend.entities.CategoryImage;
import com.scholarshare.scholarshare_backend.entities.enums.ResearchStatus;
import com.scholarshare.scholarshare_backend.exceptions.ApiException;
import com.scholarshare.scholarshare_backend.exceptions.NotFoundException;
import com.scholarshare.scholarshare_backend.mappers.CategoryMapper;
import com.scholarshare.scholarshare_backend.mappers.ImageMapper;
import com.scholarshare.scholarshare_backend.repositories.CategoryImageRepo;
import com.scholarshare.scholarshare_backend.repositories.CategoryRepo;
import com.scholarshare.scholarshare_backend.repositories.ResearchFileRepo;
import com.scholarshare.scholarshare_backend.services.CategoryService;
import com.scholarshare.scholarshare_backend.utils.ImageValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private static final int MAX_NAME_LENGTH = 100;

    private final CategoryRepo categoryRepo;
    private final CategoryImageRepo imageRepo;
    private final ResearchFileRepo researchRepo;
    private final CategoryMapper categoryMapper;
    private final ImageMapper imageMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> list() {
        return categoryRepo.findAllByOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepo.existsByNameIgnoreCase(name)) {
            throw duplicateName();
        }
        Category saved = categoryRepo.save(Category.builder().name(name).build());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public CategoryResponse rename(Long id, CategoryRequest request) {
        Category category = find(id);
        String name = request.name().trim();
        if (categoryRepo.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw duplicateName();
        }
        category.setName(name);
        return toResponse(category);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!categoryRepo.existsById(id)) {
            throw new NotFoundException("Category not found");
        }
        if (researchRepo.existsByCategoryId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "This category is used by research files and cannot be deleted");
        }
        imageRepo.deleteById(id);
        categoryRepo.deleteById(id);
    }

    @Override
    @Transactional
    public CategoryResponse setImage(Long id, MultipartFile file) {
        Category category = find(id);
        saveImage(category, file);
        return toResponse(category);
    }

    @Override
    @Transactional
    public CategoryResponse removeImage(Long id) {
        Category category = find(id);
        imageRepo.deleteById(id);
        category.setImageUrl(null);
        return toResponse(category);
    }

    @Override
    @Transactional(readOnly = true)
    public ImageDownload image(Long id) {
        return imageRepo.findById(id)
                .map(imageMapper::toDownload)
                .orElseThrow(() -> new NotFoundException("Photo not found"));
    }

    @Override
    @Transactional
    public Category findOrCreate(String rawName, MultipartFile image) {
        String name = rawName == null ? "" : rawName.trim().replaceAll("\\s+", " ");
        if (name.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please type the name of your category.");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Category name must be at most " + MAX_NAME_LENGTH + " characters.");
        }

        boolean hasImage = image != null && !image.isEmpty();
        Category category = categoryRepo.findByNameIgnoreCase(name).orElse(null);
        if (category == null) {
            category = categoryRepo.save(Category.builder().name(name).build());
            if (hasImage) {
                saveImage(category, image);
            }
        } else if (hasImage && category.getImageUrl() == null) {   // never replace a photo somebody else set
            saveImage(category, image);
        }
        return category;
    }

    // ------------------------------------------------------------------ helpers

    private Category find(Long id) {
        return categoryRepo.findById(id).orElseThrow(() -> new NotFoundException("Category not found"));
    }

    /** Stores (or replaces) the photo. The "?v=" changes every time so browsers load the new one. */
    private void saveImage(Category category, MultipartFile file) {
        ImageValidator.ValidatedImage image = ImageValidator.validate(file);
        CategoryImage photo = imageRepo.findById(category.getId())
                .orElseGet(() -> CategoryImage.builder().category(category).build());
        photo.setContentType(image.contentType());
        photo.setData(image.data());
        imageRepo.save(photo);
        category.setImageUrl("/categories/" + category.getId() + "/image?v=" + System.currentTimeMillis());
    }

    /** The category as the API shows it, including its number of approved research files. */
    private CategoryResponse toResponse(Category category) {
        long approved = researchRepo.countByCategoryIdAndStatus(category.getId(), ResearchStatus.APPROVED);
        return categoryMapper.toResponse(category, approved);
    }

    private static ApiException duplicateName() {
        return new ApiException(HttpStatus.CONFLICT, "A category with this name already exists");
    }
}
