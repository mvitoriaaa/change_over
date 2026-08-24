package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "checklist_operational_result_operator")
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class ChecklistOperationResultOperator extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "action")
    @Audited(modifiedColumnName = "action_mod")
    private String action;

    @Column(name = "time")
    @Audited(modifiedColumnName = "time_mod")
    private LocalDateTime time;

    @Column(name = "value", nullable = true)
    @Audited(modifiedColumnName = "value_mod")
    private String value;

    @Column(name = "operator_id")
    @Audited(modifiedColumnName = "operator_id_mod")
    private String operatorId;

    @Column(name = "operator_name")
    @Audited(modifiedColumnName = "operator_name_mod")
    private String operatorName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checklist_operation_result_id" , nullable = false, foreignKey = @ForeignKey(name = "fk_checklist_operation_result_operator"))
    @Audited(modifiedColumnName = "checklist_operation_result_id_mod")
    private ChecklistOperationResult checklistResult;
}
