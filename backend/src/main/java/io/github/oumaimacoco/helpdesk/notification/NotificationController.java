package io.github.oumaimacoco.helpdesk.notification;

import io.github.oumaimacoco.helpdesk.user.AppUser;
import io.github.oumaimacoco.helpdesk.user.CurrentUserService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notifications;
    private final CurrentUserService currentUsers;

    public NotificationController(NotificationService notifications, CurrentUserService currentUsers) {
        this.notifications = notifications;
        this.currentUsers = currentUsers;
    }

    @GetMapping
    public List<NotificationResponse> list(JwtAuthenticationToken authentication) {
        return notifications.list(user(authentication));
    }

    @GetMapping("/unread-count")
    public UnreadCount unreadCount(JwtAuthenticationToken authentication) {
        return notifications.unreadCount(user(authentication));
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(JwtAuthenticationToken authentication, @PathVariable Long id) {
        notifications.markRead(user(authentication), id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(JwtAuthenticationToken authentication) {
        notifications.markAllRead(user(authentication));
    }

    private AppUser user(JwtAuthenticationToken authentication) {
        return currentUsers.currentActor(authentication).user();
    }
}