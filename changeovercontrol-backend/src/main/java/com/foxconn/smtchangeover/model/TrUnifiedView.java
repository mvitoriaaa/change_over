package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.TrItemStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import org.hibernate.annotations.Synchronize;
import org.springframework.data.annotation.CreatedDate;

import java.time.LocalDateTime;

@Entity
@Immutable
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "view_tr_item")
@Subselect("SELECT * FROM view_tr_item")
@Synchronize({"tr_item", "work_orders", "wf"})
@EqualsAndHashCode(of = "rowId", callSuper = false)
public class TrUnifiedView {
    @Id
    @Column(name = "row_id")
    private String rowId;

    @Column(name = "original_id")
    private Long originalId;

    @Column(name = "tr_number")
    private String trNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "work_order_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false,
            foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT)
    )
    private WorkOrder workOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "wf_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false,
            foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT)
    )
    private Wf wf;

    @Setter(AccessLevel.PRIVATE)
    @Enumerated(EnumType.STRING)
    @Column(name = "separation_status", nullable = false)
    private TrItemStatus status;

    @Column(name = "delivery_percentage", nullable = false)
    private Integer deliveryPercentage;

    @Column(name = "justification")
    private String justification;

    @Column(name = "percentage_separation", nullable = false)
    private Integer percentageSeparation;

    @Column(name = "opened_at", updatable = false)
    @CreatedDate
    private LocalDateTime openedAt;

    public TrItem toTrItem() {
        return new TrItem(
                this.originalId,
                this.trNumber,
                this.workOrder,
                this.wf,
                this.status,
                this.deliveryPercentage,
                this.justification,
                this.percentageSeparation,
                this.openedAt
        );
    }
}