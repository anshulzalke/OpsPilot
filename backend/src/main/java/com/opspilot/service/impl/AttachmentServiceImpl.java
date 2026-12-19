package com.opspilot.service.impl;

import com.opspilot.dto.response.AttachmentResponse;
import com.opspilot.entity.Attachment;
import com.opspilot.entity.Ticket;
import com.opspilot.entity.User;
import com.opspilot.exception.ResourceNotFoundException;
import com.opspilot.mapper.TicketMapper;
import com.opspilot.repository.AttachmentRepository;
import com.opspilot.repository.TicketRepository;
import com.opspilot.repository.UserRepository;
import com.opspilot.security.TicketAccessValidator;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.AttachmentService;
import com.opspilot.util.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class AttachmentServiceImpl implements AttachmentService {

    private final AttachmentRepository attachmentRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final TicketAccessValidator accessValidator;
    private final FileStorageService fileStorageService;
    private final TicketMapper ticketMapper;

    public AttachmentServiceImpl(
            AttachmentRepository attachmentRepository,
            TicketRepository ticketRepository,
            UserRepository userRepository,
            TicketAccessValidator accessValidator,
            FileStorageService fileStorageService,
            TicketMapper ticketMapper
    ) {
        this.attachmentRepository = attachmentRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.accessValidator = accessValidator;
        this.fileStorageService = fileStorageService;
        this.ticketMapper = ticketMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttachmentResponse> listAttachments(Long ticketId, UserPrincipal principal) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        accessValidator.assertCanView(ticket, principal);

        return attachmentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId).stream()
                .map(ticketMapper::toAttachmentResponse)
                .toList();
    }

    @Override
    @Transactional
    public AttachmentResponse uploadAttachment(Long ticketId, MultipartFile file, UserPrincipal principal) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        accessValidator.assertCanView(ticket, principal);

        User uploader = userRepository.findWithRoleById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Uploader not found"));

        FileStorageService.StoredFileResult stored = fileStorageService.store(file, ticketId);

        Attachment attachment = new Attachment();
        attachment.setTicket(ticket);
        attachment.setUploadedBy(uploader);
        attachment.setOriginalFilename(stored.originalFilename());
        attachment.setStoredFilename(stored.storedFilename());
        attachment.setContentType(stored.contentType());
        attachment.setFileSize(stored.fileSize());
        attachment.setStoragePath(stored.relativeStoragePath());

        return ticketMapper.toAttachmentResponse(attachmentRepository.save(attachment));
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadableAttachment downloadAttachment(Long ticketId, Long attachmentId, UserPrincipal principal) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        accessValidator.assertCanView(ticket, principal);

        Attachment attachment = attachmentRepository.findByIdAndTicketId(attachmentId, ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));

        Resource resource = fileStorageService.loadAsResource(attachment.getStoragePath());
        return new DownloadableAttachment(attachment.getOriginalFilename(), attachment.getContentType(), resource);
    }
}
