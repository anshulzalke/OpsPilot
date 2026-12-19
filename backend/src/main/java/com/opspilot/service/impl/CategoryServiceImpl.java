package com.opspilot.service.impl;

import com.opspilot.audit.AuditService;
import com.opspilot.dto.request.CategoryRequest;
import com.opspilot.dto.response.CategoryResponse;
import com.opspilot.entity.Category;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.AuditAction;
import com.opspilot.exception.BusinessException;
import com.opspilot.exception.ResourceNotFoundException;
import com.opspilot.mapper.CategoryMapper;
import com.opspilot.repository.CategoryRepository;
import com.opspilot.repository.UserRepository;
import com.opspilot.service.CategoryService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final CategoryMapper categoryMapper;
    private final AuditService auditService;

    public CategoryServiceImpl(
            CategoryRepository categoryRepository,
            UserRepository userRepository,
            CategoryMapper categoryMapper,
            AuditService auditService
    ) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.categoryMapper = categoryMapper;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> listActive() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> listAll() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request, Long actorId, String ipAddress) {
        String name = request.name().trim();
        String slug = toSlug(name);
        if (categoryRepository.existsByNameIgnoreCase(name) || categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new BusinessException("A category with this name already exists", HttpStatus.CONFLICT);
        }

        Category category = new Category();
        category.setName(name);
        category.setSlug(slug);
        category.setDescription(request.description() != null ? request.description().trim() : null);
        category.setDefaultPriority(request.defaultPriority());
        category.setActive(request.active() == null || request.active());

        Category saved = categoryRepository.save(category);
        User actor = userRepository.findWithRoleById(actorId).orElse(null);
        auditService.log(actor, actor != null ? actor.getEmail() : null, AuditAction.ADMIN_ACTION,
                "Category", String.valueOf(saved.getId()), "Created category: " + saved.getName(), ipAddress);
        return categoryMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request, Long actorId, String ipAddress) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        String name = request.name().trim();
        if (!category.getName().equalsIgnoreCase(name) && categoryRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessException("Category name already in use", HttpStatus.CONFLICT);
        }

        category.setName(name);
        category.setSlug(toSlug(name));
        category.setDescription(request.description() != null ? request.description().trim() : null);
        category.setDefaultPriority(request.defaultPriority());
        if (request.active() != null) {
            category.setActive(request.active());
        }

        Category saved = categoryRepository.save(category);
        User actor = userRepository.findWithRoleById(actorId).orElse(null);
        auditService.log(actor, actor != null ? actor.getEmail() : null, AuditAction.ADMIN_ACTION,
                "Category", String.valueOf(saved.getId()), "Updated category: " + saved.getName(), ipAddress);
        return categoryMapper.toResponse(saved);
    }

    private String toSlug(String input) {
        return input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}
