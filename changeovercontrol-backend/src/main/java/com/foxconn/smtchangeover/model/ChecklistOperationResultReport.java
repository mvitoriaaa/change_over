package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "checklist_operation_result_report")
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class ChecklistOperationResultReport extends PersistenceMetadata{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Audited(modifiedColumnName = "checklist_operation_result_id_mod")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checklist_operation_result_id", foreignKey = @ForeignKey(name = "fk_checklist_operation_result_report"))
    private ChecklistOperationResult checklistOperationResult;

    @Audited(modifiedColumnName = "description moel")
    @Column(name = "report")
    private String report;

    @Column(name = "time")
    @Audited(modifiedColumnName = "time_mod")
    private LocalDateTime time;
}
