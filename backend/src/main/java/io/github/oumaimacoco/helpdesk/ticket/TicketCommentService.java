package io.github.oumaimacoco.helpdesk.ticket;

import io.github.oumaimacoco.helpdesk.common.BusinessRuleException;
import io.github.oumaimacoco.helpdesk.user.Actor;
import io.github.oumaimacoco.helpdesk.user.AppUser;
import io.github.oumaimacoco.helpdesk.user.AppUserRepository;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketCommentService {

    private final TicketService ticketService;
    private final TicketCommentRepository comments;
    private final AppUserRepository users;
    private final TicketHistory ticketHistory;
    private final TicketDeadlines deadlines;

    public TicketCommentService(TicketService ticketService, TicketCommentRepository comments,
                                AppUserRepository users, TicketHistory ticketHistory,
                                TicketDeadlines deadlines) {
        this.ticketService = ticketService;
        this.comments = comments;
        this.users = users;
        this.ticketHistory = ticketHistory;
        this.deadlines = deadlines;
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> list(Actor actor, Long ticketId) {
        Ticket ticket = ticketService.findVisible(actor, ticketId);
        return comments.findByTicketOrderByCreatedAtAsc(ticket).stream()
                .map(CommentResponse::from)
                .toList();
    }

    @Transactional
    public CommentResponse answer(Actor actor, Long ticketId, CreateCommentRequest request) {
        Ticket ticket = ticketService.findVisible(actor, ticketId);
        if (!ticket.isRequestedBy(actor.user())) {
            throw new AccessDeniedException("Only the requester can answer an information request");
        }
        if (ticket.getStatus() != TicketStatus.WAITING_FOR_USER) {
            throw new BusinessRuleException("There is no open information request on this ticket");
        }

        AppUser author = users.getReferenceById(actor.user().getId());
        TicketComment answer = comments.save(new TicketComment(ticket, author, request.body().strip()));

        TicketStatus fromStatus = ticket.getStatus();
        ticket.provideInfo();
        deadlines.update(ticket, fromStatus);
        ticketHistory.record(ticket, author, TicketEventType.INFO_PROVIDED, fromStatus, null);
        comments.flush();
        return CommentResponse.from(answer);
    }
}