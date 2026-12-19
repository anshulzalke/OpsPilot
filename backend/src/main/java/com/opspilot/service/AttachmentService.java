package com.opspilot.service;

import com.opspilot.dto.response.AttachmentResponse;
import com.opspilot.security.UserPrincipal;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AttachmentService {

    record DownloadableAttachment(String filename, String contentType, Resource resource) {}

    List<AttachmentResponse> listAttachments(Long ticketId, UserPrincipal principal);

    AttachmentResponse uploadAttachment(Long ticketId, MultipartFile file, UserPrincipal principal);

    DownloadableAttachment downloadAttachment(Long ticketId, Long attachmentId, UserPrincipal principal);
}
