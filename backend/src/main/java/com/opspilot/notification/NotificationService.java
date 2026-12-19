package com.opspilot.notification;

import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.response.NotificationResponse;
import com.opspilot.entity.Ticket;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.NotificationType;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    NotificationResponse notifyUser(User recipient, Ticket ticket, NotificationType type, String title, String message);

    void notifyAllAdmins(Ticket ticket, NotificationType type, String title, String message);

    PageResponse<NotificationResponse> listMyNotifications(Long userId, Pageable pageable);

    long countUnread(Long userId);

    NotificationResponse markAsRead(Long notificationId, Long userId);

    int markAllAsRead(Long userId);
}
