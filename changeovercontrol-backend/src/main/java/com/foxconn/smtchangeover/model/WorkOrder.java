package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.annotations.HistorySummaryField;
import com.foxconn.smtchangeover.enums.Status;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.Set;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "work_orders")
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
@ToString(exclude = {"bom", "feederList", "trItem"})
@HistorySummaryField(fields = {"woNumber"}, format = "Work Order Number: %s")
public class WorkOrder extends WorkOrderBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "bom_id", foreignKey = @ForeignKey(name = "fk_bom_wo"), nullable = true)
    @Audited(modifiedColumnName = "bom_id_mod")
    private Bom bom;

    @ManyToOne
    @JoinColumn(name = "feeder_list_id", foreignKey = @ForeignKey(name = "fk_feeder_list_wo"), nullable = true)
    @Audited(modifiedColumnName = "feeder_list_id_mod")
    private FeederList feederList;

    @OneToOne(mappedBy = "workOrder", fetch = FetchType.LAZY)
    @Audited(modifiedColumnName = "checklist_operation_id_mod")
    private ChecklistOperation checklistOperation;

    @OneToOne(mappedBy = "workOrder")
    private TrItem trItem;

    @Column(name = "initial_ppid")
    @Audited(modifiedColumnName = "initial_ppid_mod")
    private Long initialPPID;

    @Column(name = "final_ppid")
    @Audited(modifiedColumnName = "final_ppid_mod")
    private Long finalPPID;

    @Column(name = "opened_at", updatable = false)
    @Audited(modifiedColumnName = "opened_at_mod")
    private LocalDateTime openedAt;

    @Column(name = "finalized_at")
    @Setter(AccessLevel.PROTECTED)
    @Audited(modifiedColumnName = "finalized_at_mod")
    private LocalDateTime finalizedAt;

    @Override
    protected void doOnPrePersist() {
        if (this.getStatus() == null) {
            this.setStatus(Status.NO_STARTED);
        }
        if (this.getPriority() == null) {
            this.setPriority(0);
        }
    }

    @Override
    protected void doOnPreUpdate() {
        if (this.getFinalizedAt() == null && isFinalStatus()) {
            this.setFinalizedAt(LocalDateTime.now());
        } else if (!(this.getFinalizedAt() == null && isFinalStatus())) {
            this.setFinalizedAt(null);
        }
    }

    private boolean isFinalStatus() {
        if (this.getStatus() == null) {
            return false;
        }

        return Set.of(
                Status.COMPLETED,
                Status.CANCELLED
        ).contains(this.getStatus());
    }
}