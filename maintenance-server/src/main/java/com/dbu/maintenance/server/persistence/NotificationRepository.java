
package com.dbu.maintenance.server.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository
        extends JpaRepository<NotificationEntity, Long> {

    List<NotificationEntity>
    findByRecipientUsernameOrderByCreatedAtDesc(String username);

    List<NotificationEntity>
    findByRecipientUsernameAndReadFalseOrderByCreatedAtDesc(
            String username
    );

    List<NotificationEntity> findAllByOrderByCreatedAtDesc();
}
