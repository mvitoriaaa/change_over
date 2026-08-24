package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "recently_canceled_wo")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id", callSuper = false)
public class RecentlyCanceledWo extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "work_order_id",
            referencedColumnName = "id",
            foreignKey = @ForeignKey(name = "fk_recently_canceled_wo_wo_id"),
            unique = true,
            nullable = false
    )
    private WorkOrder workOrder;

    @Column(name = "canceled_at", nullable = false)
    @CreatedDate
    private LocalDateTime canceledAt;
}