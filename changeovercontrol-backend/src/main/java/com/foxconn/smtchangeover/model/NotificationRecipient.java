package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.foxconn.smtchangeover.enums.NotificationRecipientStatus;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "notification_recipients")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id", callSuper = false)
@EntityListeners(AuditingEntityListener.class)
@Audited(withModifiedFlag = true)
@ToString(onlyExplicitlyIncluded = true)
public class NotificationRecipient extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notification_id", nullable = false)
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "notification_id_mod")
    private Notification notification;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", referencedColumnName = "registration_number", nullable = false)
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "employee_id_mod")
    private User employee;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private UserResponsibility role;

    @Column(name = "requires_ack", nullable = false)
    @Builder.Default
    private boolean requiresAck = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private NotificationRecipientStatus status;

    @Column(name = "retry_interval_hours")
    private Integer retryIntervalHours;

    @Column(name = "max_retries")
    private Integer maxRetries;

    @Column(name = "next_retry_at")
    private LocalDateTime nextRetryAt;

    @Column(name = "last_sent_at")
    private LocalDateTime lastSentAt;

    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;

    @Column(name = "escalation_level")
    private Integer escalationLevel;

    @Column(name = "response_at")
    private LocalDateTime responseAt;

    @Column(name = "response_type")
    private String responseType;

    @Column(name = "read_at", nullable = true)
    private LocalDateTime readAt;

    @OneToMany(
            mappedBy = "notificationRecipient",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @ToString.Exclude
    @JsonManagedReference
    @Builder.Default
    private List<NotificationRecipientMessage> messages = List.of();

    @OneToMany(
            mappedBy = "recipient",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @ToString.Exclude
    @JsonManagedReference
    @Builder.Default
    private List<NotificationDelivey> deliveries = List.of();

    @OneToMany(
            mappedBy = "recipient",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @ToString.Exclude
    @JsonManagedReference
    @Builder.Default
    private List<ActionLink> actionLinks = List.of();
}
