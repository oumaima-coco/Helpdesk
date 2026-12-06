package io.github.oumaimacoco.helpdesk.notification;

import io.github.oumaimacoco.helpdesk.common.NotFoundException;
import io.github.oumaimacoco.helpdesk.user.AppUser;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notifications;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(AppUser user) {
        return notifications.findTop30ByRecipientOrderByIdDesc(user).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UnreadCount unreadCount(AppUser user) {
        return new UnreadCount(notifications.countByRecipientAndReadAtIsNull(user));
    }

    @Transactional
    public void markRead(AppUser user, Long id) {
        Notification notification = notifications.findByIdAndRecipient(id, user)
                .orElseThrow(() -> new NotFoundException("Notification " + id + " not found"));
        notification.markRead(clock.instant());
    }

    @Transactional
    public void markAllRead(AppUser user) {
        Instant now = clock.instant();
        notifications.findByRecipientAndReadAtIsNull(user).forEach(notification -> notification.markRead(now));
    }
}