package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.annotations.HistorySummaryField;
import com.foxconn.smtchangeover.enums.AssemblyStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "assembly")
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
@ToString(exclude = {"workOrder"})
@HistorySummaryField(fields = {"status"}, format = "Assembly Status: %s")
public class Assembly extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "work_order_id", foreignKey = @ForeignKey(name = "fk_assembly_work_order"), nullable = false)
    @Audited(modifiedColumnName = "work_order_id_mod")
    private WorkOrder workOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Audited(modifiedColumnName = "status_mod")
    @Setter(AccessLevel.NONE)
    private AssemblyStatus status = AssemblyStatus.NO_STARTED;

    // Campo atualizado via evento do Warehouse
    @Column(name = "material_received_percentage")
    @Audited(modifiedColumnName = "material_received_percentage_mod")
    private Integer materialReceivedPercentage = 0;

    // NOVO: Tempo Padrão do Ciclo em Minutos (Ex: 240min = 4h)
    @Column(name = "standard_cycle_time")
    @Audited(modifiedColumnName = "standard_cycle_time_mod")
    private Integer standardCycleTime;

    // SALDO DE TEMPO
    @Column(name = "remaining_time_minutes")
    @Audited(modifiedColumnName = "remaining_time_minutes_mod")
    private Long remainingTimeMinutes;

    @Column(name = "start_time")
    @Audited(modifiedColumnName = "start_time_mod")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    @Audited(modifiedColumnName = "end_time_mod")
    private LocalDateTime endTime;

    @Column(name = "started_by")
    @Audited(modifiedColumnName = "started_by_mod")
    private String startedBy;

    @Column(name = "finished_by")
    @Audited(modifiedColumnName = "finished_by_mod")
    private String finishedBy;

    @Column(name = "justification")
    @Audited(modifiedColumnName = "justification_mod")
    private String justification;

    @Column(name = "double_check_percentage")
    @Audited(modifiedColumnName = "double_check_percentage_mod")
    private Integer doubleCheckPercentage;

    @Column(name = "uploaded_at", updatable = false)
    @CreatedDate
    @Audited(modifiedColumnName = "uploaded_at_mod")
    private LocalDateTime uploadedAt;

    // Acesso 'package-private'
    void syncStatus(AssemblyStatus newStatus) {
        this.status = newStatus;
    }
}