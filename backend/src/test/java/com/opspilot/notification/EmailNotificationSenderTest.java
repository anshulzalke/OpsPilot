package com.opspilot.notification;

import com.opspilot.entity.SystemSetting;
import com.opspilot.repository.SystemSettingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailNotificationSenderTest {

    @Mock
    private JavaMailSender mailSender;
    @Mock
    private SystemSettingRepository settingRepository;

    @Test
    void returnsFailureResultWithoutThrowingWhenSmtpFails() {
        SystemSetting enabled = new SystemSetting();
        enabled.setSettingKey("email_notifications_enabled");
        enabled.setSettingValue("true");
        when(settingRepository.findById("email_notifications_enabled")).thenReturn(Optional.of(enabled));
        doThrow(new MailSendException("SMTP connection refused")).when(mailSender).send(any(SimpleMailMessage.class));

        EmailNotificationSender sender = new EmailNotificationSender(mailSender, settingRepository, "noreply@opspilot.local");
        EmailNotificationSender.EmailSendResult result = sender.sendSafe("emp@opspilot.local", "Subject", "Body");

        assertFalse(result.sent());
        assertNotNull(result.error());
        assertTrue(result.error().contains("SMTP connection refused"));
    }
}
