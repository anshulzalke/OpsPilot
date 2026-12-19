package com.opspilot.service;

import com.opspilot.entity.Comment;
import com.opspilot.entity.Ticket;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.AssignmentType;
import com.opspilot.entity.enums.TicketStatus;

public interface TicketLifecycleHook {

    default void onTicketCreated(Ticket ticket) {}

    default void onTicketAssigned(Ticket ticket, User agent, AssignmentType assignmentType) {}

    default void onTicketUnassignedNoAgent(Ticket ticket) {}

    default void onTicketStatusChanged(Ticket ticket, TicketStatus fromStatus, TicketStatus toStatus) {}

    default void onPublicReply(Ticket ticket, Comment comment) {}
}
