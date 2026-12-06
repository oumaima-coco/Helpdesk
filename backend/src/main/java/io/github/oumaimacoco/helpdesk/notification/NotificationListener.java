package io.github.oumaimacoco.helpdesk.notification;

import io.github.oumaimacoco.helpdesk.team.Team;
import io.github.oumaimacoco.helpdesk.ticket.Ticket;
import io.github.oumaimacoco.helpdesk.ticket.TicketChanged;
import io.github.oumaimacoco.helpdesk.ticket.TicketEventType;
import io.github.oumaimacoco.helpdesk.user.AppUser;
import io.github.oumaimacoco.helpdesk.user.AppUserRepository;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationListener {

    private static final Set<TicketEventType> FOR_REQUESTER = EnumSet.of(
            TicketEventType.TAKEN,
            TicketEventType.ASSIGNED,
            TicketEventType.STARTED,
            TicketEventType.INFO_REQUESTED,
            TicketEventType.RESOLVED,
            TicketEventType.ESCALATED);

    private static final Set<TicketEventType> FOR_ASSIGNEE = EnumSet.of(
            TicketEventType.ASSIGNED,
            TicketEventType.INFO_PROVIDED,
            TicketEventType.CONFIRMED,
            TicketEventType.REOPENED);

    private static final Set<TicketEventType> FOR_TEAM = EnumSet.of(
            TicketEventType.CREATED,
            TicketEventType.CANCELLED);

    private static final Set<TicketEventType> FOR_TEAM_LEADS = EnumSet.of(
            TicketEventType.ESCALATED,
            TicketEventType.OVERDUE,
            TicketEventType.PICKUP_OVERDUE);

    private final NotificationRepository notifications;
    private final AppUserRepository users;

    public NotificationListener(NotificationRepository notifications, AppUserRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    @EventListener
    public void on(TicketChanged change) {
        Ticket ticket = change.ticket();
        TicketEventType type = change.type();
        Team team = ticket.getCategory().getTeam();

        Map<Long, AppUser> recipients = new LinkedHashMap<>();
        if (FOR_REQUESTER.contains(type)) {
            add(recipients, ticket.getRequester());
        }
        if (FOR_ASSIGNEE.contains(type)) {
            add(recipients, ticket.getAssignee());
        }
        if (type == TicketEventType.OVERDUE) {
            add(recipients, change.previousAssignee());
        }
        if (FOR_TEAM.contains(type)) {
            users.findByTeam(team).forEach(user -> add(recipients, user));
        }
        if (FOR_TEAM_LEADS.contains(type)) {
            users.findByTeamAndTeamLeadTrue(team).forEach(user -> add(recipients, user));
        }

        AppUser actor = change.actor();
        if (actor != null) {
            recipients.remove(actor.getId());
        }
        String actorName = actor == null ? null : actor.getFullName();
        recipients.values().forEach(recipient ->
                notifications.save(new Notification(recipient, ticket, type, actorName)));
    }

    private static void add(Map<Long, AppUser> recipients, AppUser user) {
        if (user != null) {
            recipients.putIfAbsent(user.getId(), user);
        }
    }
}