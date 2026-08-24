
package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.AssemblyStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import org.hibernate.annotations.Synchronize;

import java.time.LocalDateTime;

@Entity
@Table(name = "view_assembly")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "rowId", callSuper = false)
@Immutable
@Subselect("SELECT * FROM view_assembly")
@Synchronize({"assembly", "work_orders", "checklist_operation", "tr_item"})
public class AssemblyUnifiedView {

    @Id
    @Column(name = "row_id")
    private String rowId;

    @Column(name = "original_id")
    private Long originalId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_order_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false,
            foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT)
    )
    private WorkOrder workOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "assembly_status")
    private AssemblyStatus assemblyStatus;

    @Column(name = "material_received_percentage")
    private Integer materialReceivedPercentage;

    @Column(name = "standard_cycle_time")
    private Integer standardCycleTime;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "started_by")
    private String startedBy;

    @Column(name = "finished_by")
    private String finishedBy;

    @Column(name = "justification")
    private String justification;

    @Column(name = "double_check_percentage")
    private Integer doubleCheckPercentage;

    @Column(name = "uploaded_at")
    private LocalDateTime uploadedAt;

    @Column(name = "checklist_status")
    private String checklistStatus;

    @Column(name = "separation_completed")
    private Integer separationCompleted;

    /**
     * Verifica se a separação foi concluída
     */
    public boolean isSeparationCompleted() {
        return materialReceivedPercentage != null && materialReceivedPercentage >= 1;
    }


    /**
     * Retorna o display do material recebido (com traço se não houver material)
     */
    public String getMaterialReceivedDisplay() {
        if (materialReceivedPercentage == null || materialReceivedPercentage == 0) {
            return "-";
        }
        return materialReceivedPercentage + "%";
    }
}