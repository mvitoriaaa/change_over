package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.foxconn.smtchangeover.enums.LanguageRef;
import com.foxconn.smtchangeover.enums.NotificationChannel;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "notification_recipient_messages")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id", callSuper = false)
@EntityListeners(AuditingEntityListener.class)
@Audited(withModifiedFlag = true)
@ToString(onlyExplicitlyIncluded = true)
public class NotificationRecipientMessage extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "channel")
    @NotNull
    @Enumerated(EnumType.STRING)
    private NotificationChannel channel;

    @Column(name = "language_code")
    @NotNull(message = "Language code is required")
    @NotBlank(message = "Language code cannot be blank")
    private String languageCode = LanguageRef.PT_BR.getCode();

    @Column(name = "subject", columnDefinition = "NVARCHAR(MAX)")
    @NotNull(message = "Subject is required")
    @NotBlank(message = "Subject cannot be blank")
    private String subject;

    @Column(name = "message", columnDefinition = "NVARCHAR(MAX)")
    @NotNull(message = "Message is required")
    @NotBlank(message = "Message cannot be blank")
    private String message;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notification_recipient_id", foreignKey = @ForeignKey(name = "fk_notification_recipient_messages"))
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "notification_recipient_id_mod")
    private NotificationRecipient notificationRecipient;
}