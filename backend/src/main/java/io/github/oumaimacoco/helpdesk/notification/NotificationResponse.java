package io.github.oumaimacoco.helpdesk.notification;

import io.github.oumaimacoco.helpdesk.ticket.TicketEventType;
import java.time.Instant;

public record NotificationResponse(
        Long id,
        Long ticketId,
        String ticketReference,
        String ticketTitle,
        TicketEventType type,
        String actorName,
        boolean read,
        Instant createdAt) {

    static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getTicket().getId(),
                notification.getTicket().getReference(),
                notification.getTicket().getTitle(),
                notification.getType(),
                notification.getActorName(),
                notification.isRead(),
                notification.getCreatedAt());
    }
}