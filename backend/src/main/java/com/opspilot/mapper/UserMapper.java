package com.opspilot.mapper;

import com.opspilot.dto.response.UserResponse;
import com.opspilot.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().getName(),
                user.getDepartment(),
                user.getJobTitle(),
                user.getPhone(),
                user.isActive(),
                user.isAgentAvailable(),
                user.getMaxActiveTickets(),
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }
}
