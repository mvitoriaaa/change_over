package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "checklist_occurrence")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id", callSuper = false)
@Audited(withModifiedFlag = true)
public class ChecklistOccurrence extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id")
    @Audited(modifiedColumnName = "external_id_mod")
    private Long externalId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checklist_operation_result_id", nullable = false, foreignKey = @ForeignKey(name = "fk_occurrence_checklist_operation_result"))
    @Audited(modifiedColumnName = "checklist_operation_result_id_mod")
    private ChecklistOperationResult checklistOperationResult;

    @Column(name = "technique")
    @Audited(modifiedColumnName = "technique_mod")
    private boolean technique;

    @Column(name = "occurrence")
    @Audited(modifiedColumnName = "occurrence_mod")
    @NotNull
    @Size(min = 10, message = "Occurrence must be at least 10 characters")
    private String occurrence;

    @Column(name = "solution")
    @Audited(modifiedColumnName = "solution_mod")
    private String solution;

    @Column(name = "feedback")
    @Audited(modifiedColumnName = "feedback_mod")
    private boolean feedback;

    @Column(name = "ia_solution")
    @Audited(modifiedColumnName = "ia_solution_mod")
    private String iaSolution;
}
