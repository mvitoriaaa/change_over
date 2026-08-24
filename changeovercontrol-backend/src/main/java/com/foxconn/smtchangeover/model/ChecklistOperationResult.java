package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Table(name = "checklist_operational_result")
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class ChecklistOperationResult extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Audited(modifiedColumnName = "checklist_operation_id_mod")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checklist_operational_id" , foreignKey = @ForeignKey(name = "fk_checklist_operational"))
    private ChecklistOperation checklistOperation;

    @Audited(modifiedColumnName = "checklist_item_id_mod")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checklist_item_id", foreignKey = @ForeignKey(name = "fk_checklist_itens"))
    private ChecklistItens checklistItem;

    @Column(name = "start_time")
    @Audited(modifiedColumnName = "start_time_mod")
    private LocalDateTime startTime;

    @Version
    private Long version;

    @Column(name = "end_time")
    @Audited(modifiedColumnName = "end_time_mod")
    private LocalDateTime endTime;

    @Column(name = "value")
    @Audited(modifiedColumnName = "value_mod")
    private String value;

    @OneToMany(mappedBy = "checklistOperationResult", fetch = FetchType.LAZY)
    @Audited(modifiedColumnName = "checklistOperationResult")
    private Set<ChecklistOperationResultReport> resultReports;

    @OneToMany(mappedBy = "checklistResult", fetch = FetchType.LAZY)
    @Audited(modifiedColumnName = "checklistResult")
    private Set<ChecklistOperationResultOperator> operators;
}
