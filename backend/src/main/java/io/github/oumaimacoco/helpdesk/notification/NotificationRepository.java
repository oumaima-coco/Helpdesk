package io.github.oumaimacoco.helpdesk.notification;

import io.github.oumaimacoco.helpdesk.user.AppUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop30ByRecipientOrderByIdDesc(AppUser recipient);

    long countByRecipientAndReadAtIsNull(AppUser recipient);

    List<Notification> findByRecipientAndReadAtIsNull(AppUser recipient);

    Optional<Notification> findByIdAndRecipient(Long id, AppUser recipient);
}