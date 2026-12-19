package com.opspilot.service;

import com.opspilot.dto.request.CreateCommentRequest;
import com.opspilot.dto.response.CommentResponse;
import com.opspilot.security.UserPrincipal;

import java.util.List;

public interface CommentService {

    List<CommentResponse> listComments(Long ticketId, UserPrincipal principal);

    CommentResponse addComment(Long ticketId, CreateCommentRequest request, UserPrincipal principal);
}
