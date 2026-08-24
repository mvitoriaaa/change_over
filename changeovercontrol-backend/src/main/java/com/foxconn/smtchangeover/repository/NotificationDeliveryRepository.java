package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.enums.NotificationChannel;
import com.foxconn.smtchangeover.model.NotificationDelivey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivey, Long> {

    List<NotificationDelivey> findByRecipientId(Long recipientId);

    List<NotificationDelivey> findByRecipientIdAndChannel(Long recipientId, NotificationChannel channel);
}
