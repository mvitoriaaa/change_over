package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.NotificationRecipientMessage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRecipientMessageRepository extends JpaRepository<NotificationRecipientMessage, Long> {
}
