package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.CheckListOperationStatus;
import com.foxconn.smtchangeover.enums.ChecklistOperationType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "checklist_operation")
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class ChecklistOperation extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_work_order", foreignKey = @ForeignKey(name = "fk_checklist_operation_work_order"), unique = true)
    @Audited(modifiedColumnName = "id_work_order_mod")
    private WorkOrder workOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_checklist", foreignKey = @ForeignKey(name = "fk_checklist_operation_checklist"), nullable = true)
    @Audited(modifiedColumnName = "id_checklist_mod")
    private Checklist checklist;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_flow", foreignKey = @ForeignKey(name = "fk_checklist_operation_flow"), nullable = true)
    @Audited(modifiedColumnName = "id_flow_mod")
    private Flow flow;

    @Column(name = "part_number", nullable = true)
    @Audited(modifiedColumnName = "part_number_mod")
    private String partNumber;

    @Column(name = "smt_line", nullable = true)
    @Audited(modifiedColumnName = "smt_line_mod")
    private String smtLine;

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "checklistOperation")
    @NotAudited
    private List<ChecklistOperationResult> results;

    @Column(name = "start_time", nullable = true)
    @Audited(modifiedColumnName = "start_time_mod")
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = true)
    @Audited(modifiedColumnName = "end_time_order_mod")
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    @NotNull(message = "Status is required")
    @Audited(modifiedColumnName = "status_mod")
    private CheckListOperationStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = true)
    @Audited(modifiedColumnName = "type_mod")
    private ChecklistOperationType type;

    @Column(name = "delay_time", nullable = true)
    @Audited(modifiedColumnName = "delay_time_mod")
    private Long delayTime;

    @Column(name = "analytics_changeover_id", nullable = true)
    @Audited(modifiedColumnName = "analytics_changeover_id_mod")
    private Long analyticsChangeoverId;

    @Transient
    private Long totalTime;

    public long calculateDurationInMinutes() {
        if (startTime == null || endTime == null) {
            return 0L;
        }
        return Duration.between(startTime, endTime).toMinutes();
    }


}