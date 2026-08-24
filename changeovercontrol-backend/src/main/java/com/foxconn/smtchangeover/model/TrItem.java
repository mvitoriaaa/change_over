package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.TrItemStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "tr_item")
@Data
@AllArgsConstructor(access = AccessLevel.PACKAGE)
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id")
@ToString(exclude = {"workOrder", "wf"})
public class TrItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tr_number")
    @Audited(modifiedColumnName = "tr_number_mod")
    private String trNumber;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_order_id")
    @Audited(modifiedColumnName = "work_order_id_mod")
    private WorkOrder workOrder;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wf_id", unique = false)
    @Audited(modifiedColumnName = "wf_id_mod")
    private Wf wf;

    @Setter(AccessLevel.PRIVATE)
    @Enumerated(EnumType.STRING)
    @Column(name = "separation_status", nullable = false)
    @Audited(modifiedColumnName = "separation_status_mod")
    private TrItemStatus status;

    @Column(name = "delivery_percentage", nullable = false, unique = false)
    @Audited(modifiedColumnName = "delivery_percentage_mod")
    private int deliveryPercentage;

    @Column(name = "justification")
    @Audited(modifiedColumnName = "justification_mod")
    private String justification;

    @Column(name = "percentage_separation", nullable = false, unique = false)
    @Audited(modifiedColumnName = "percentage_separation_mod")
    private int percentageSeparation;

    @Column(name = "opened_at", updatable = false)
    @CreatedDate
    @Audited(modifiedColumnName = "opened_at_mod")
    private LocalDateTime openedAt;

    @Builder
    public TrItem(
            String trNumber,
            WorkOrder workOrder,
            Wf wf
    ) {
        this.trNumber = trNumber;
        this.workOrder = workOrder;
        this.wf = wf;
        this.status = TrItemStatus.NO_STARTED;
        this.deliveryPercentage = 0;
        this.percentageSeparation = 0;
    }

    public void noStarted() {
        this.status = this.status.noStarted(this);
    }

    public void inProgress() {
        this.status = this.status.inProgress(this);
    }

    public void completed() {
        this.status = this.status.completed(this);
    }

    public void canceled() {
        this.status = this.status.cancelled(this);
    }
}