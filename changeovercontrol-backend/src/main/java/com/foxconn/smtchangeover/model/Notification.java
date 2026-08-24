package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.foxconn.smtchangeover.enums.NotificationContextType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.util.ArrayList;
import java.util.List;
@Entity
@Table(name = "notifications")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id", callSuper = false)
@EntityListeners(AuditingEntityListener.class)
@Audited(withModifiedFlag = true)
@ToString(onlyExplicitlyIncluded = true)
public class Notification extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "type_id", nullable = false)
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "type_id_mod")
    private NotificationType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "context_type")
    private NotificationContextType contextType;

    @Column(name = "context_id")
    private Long contextId;

    @Column(name = "action_url_template")
    private String actionUrlTemplate;

    @Column(name = "invalidate_link_on_open", nullable = false)
    @Builder.Default
    private boolean invalidateLinkOnOpen = true;

    @Column(name = "send_email", nullable = false)
    @Builder.Default
    @Audited(modifiedColumnName = "send_email_mod")
    private boolean sendEmail = true;

    @Column(name = "send_in_app", nullable = false)
    @Builder.Default
    @Audited(modifiedColumnName = "send_in_app_mod")
    private boolean sendInApp = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "triggered_by_employee_id", referencedColumnName = "registration_number")
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "triggered_by_employee_id_mod")
    private User triggeredByEmployee;

    @OneToMany(
            mappedBy = "notification",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @ToString.Exclude
    @JsonManagedReference
    @Builder.Default
    private List<NotificationRecipient> recipients = new ArrayList<>();
}
