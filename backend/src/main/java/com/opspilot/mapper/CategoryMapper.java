package com.opspilot.mapper;

import com.opspilot.dto.response.CategoryResponse;
import com.opspilot.entity.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.getDefaultPriority(),
                category.isActive()
        );
    }
}
