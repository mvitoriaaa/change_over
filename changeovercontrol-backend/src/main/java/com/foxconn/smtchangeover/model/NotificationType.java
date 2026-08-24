package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "notification_types")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id", callSuper = false)
@EntityListeners(AuditingEntityListener.class)
@Audited(withModifiedFlag = true)
@ToString(onlyExplicitlyIncluded = true)
public class NotificationType extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true)
    private String code;

    @Column(name = "description")
    private String description;

    @Column(name = "default_retry_interval_hours")
    private Integer defaultRetryIntervalHours;

    @Column(name = "default_max_retries")
    private Integer defaultMaxRetries;
}
