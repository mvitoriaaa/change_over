package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "user_notification_modules")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id", callSuper = false)
@EntityListeners(AuditingEntityListener.class)
@Audited(withModifiedFlag = true)
@ToString(onlyExplicitlyIncluded = true)
public class UserNotificationModule extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_user_notification_modules_user"))
    @ToString.Exclude
    @Audited(modifiedColumnName = "user_id_mod")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notification_module_id", nullable = false, foreignKey = @ForeignKey(name = "fk_user_notification_modules_notification_module"))
    @ToString.Exclude
    @Audited(modifiedColumnName = "notification_module_id_mod")
    private NotificationModules notificationModule;
}
