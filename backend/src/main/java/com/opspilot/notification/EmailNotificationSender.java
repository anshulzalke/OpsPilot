package com.opspilot.notification;

import com.opspilot.entity.SystemSetting;
import com.opspilot.repository.SystemSettingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationSender {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationSender.class);

    private final JavaMailSender mailSender;
    private final SystemSettingRepository settingRepository;
    private final String fromAddress;

    public EmailNotificationSender(
            JavaMailSender mailSender,
            SystemSettingRepository settingRepository,
            @Value("${opspilot.mail.from:noreply@opspilot.local}") String fromAddress
    ) {
        this.mailSender = mailSender;
        this.settingRepository = settingRepository;
        this.fromAddress = fromAddress;
    }

    public EmailSendResult sendSafe(String toEmail, String subject, String body) {
        boolean enabled = settingRepository.findById("email_notifications_enabled")
                .map(SystemSetting::getSettingValue)
                .map(Boolean::parseBoolean)
                .orElse(false);

        if (!enabled) {
            return new EmailSendResult(false, null);
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject("[OpsPilot] " + subject);
            message.setText(body);
            mailSender.send(message);
            return new EmailSendResult(true, null);
        } catch (Exception ex) {
            log.warn("Email delivery failed for {}: {}", toEmail, ex.getMessage());
            String errorMsg = ex.getMessage();
            if (errorMsg != null && errorMsg.length() > 450) {
                errorMsg = errorMsg.substring(0, 450);
            }
            return new EmailSendResult(false, errorMsg != null ? errorMsg : ex.getClass().getSimpleName());
        }
    }

    public record EmailSendResult(boolean sent, String error) {}
}
