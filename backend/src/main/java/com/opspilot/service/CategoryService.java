package com.opspilot.service;

import com.opspilot.dto.request.CategoryRequest;
import com.opspilot.dto.response.CategoryResponse;

import java.util.List;

public interface CategoryService {

    List<CategoryResponse> listActive();

    List<CategoryResponse> listAll();

    CategoryResponse create(CategoryRequest request, Long actorId, String ipAddress);

    CategoryResponse update(Long id, CategoryRequest request, Long actorId, String ipAddress);
}
