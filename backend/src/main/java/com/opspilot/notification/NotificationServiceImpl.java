package com.opspilot.notification;

import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.response.NotificationResponse;
import com.opspilot.entity.Notification;
import com.opspilot.entity.Ticket;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.NotificationType;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.exception.ResourceNotFoundException;
import com.opspilot.mapper.SlaAndEscalationMapper;
import com.opspilot.repository.NotificationRepository;
import com.opspilot.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SlaAndEscalationMapper mapper;
    private final SimpMessagingTemplate messagingTemplate;
    private final EmailNotificationSender emailSender;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            SlaAndEscalationMapper mapper,
            SimpMessagingTemplate messagingTemplate,
            EmailNotificationSender emailSender
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.messagingTemplate = messagingTemplate;
        this.emailSender = emailSender;
    }

    @Override
    @Transactional
    public NotificationResponse notifyUser(User recipient, Ticket ticket, NotificationType type, String title, String message) {
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setTicket(ticket);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);

        EmailNotificationSender.EmailSendResult emailResult =
                emailSender.sendSafe(recipient.getEmail(), title, message);
        notification.setEmailSent(emailResult.sent());
        notification.setEmailError(emailResult.error());

        Notification saved = notificationRepository.save(notification);
        NotificationResponse dto = mapper.toNotificationResponse(saved);

        try {
            messagingTemplate.convertAndSendToUser(recipient.getEmail(), "/queue/notifications", dto);
        } catch (Exception ex) {
            log.warn("WebSocket notification push failed for {}: {}", recipient.getEmail(), ex.getMessage());
        }

        return dto;
    }

    @Override
    @Transactional
    public void notifyAllAdmins(Ticket ticket, NotificationType type, String title, String message) {
        List<User> admins = userRepository.findByRoleNameAndActiveTrue(RoleName.ADMIN);
        for (User admin : admins) {
            notifyUser(admin, ticket, type, title, message);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> listMyNotifications(Long userId, Pageable pageable) {
        Page<NotificationResponse> page = notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId, pageable)
                .map(mapper::toNotificationResponse);
        return PageResponse.from(page);
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(Long userId) {
        return notificationRepository.countByRecipientIdAndReadFalse(userId);
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findByIdAndRecipientId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return mapper.toNotificationResponse(notification);
    }

    @Override
    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllReadForRecipient(userId, Instant.now());
    }
}
