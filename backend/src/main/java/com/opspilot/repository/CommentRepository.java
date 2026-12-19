package com.opspilot.repository;

import com.opspilot.entity.Comment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @EntityGraph(attributePaths = {"author", "author.role"})
    List<Comment> findByTicketIdAndInternalNoteFalseOrderByCreatedAtAsc(Long ticketId);

    @EntityGraph(attributePaths = {"author", "author.role"})
    List<Comment> findByTicketIdOrderByCreatedAtAsc(Long ticketId);
}
