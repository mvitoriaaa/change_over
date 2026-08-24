package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "requirements")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited
@EqualsAndHashCode(of = "id", callSuper = false)
public class Requirements extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dependent_checklist_item_id", nullable = false, foreignKey = @ForeignKey(name = "fk_requirements_dependent_checklist_item"))
    @Audited(modifiedColumnName = "dependent_checklist_item_mod")
    @JsonBackReference
    private ChecklistItens blockedChecklistItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "required_checklist_item_id", nullable = false, foreignKey = @ForeignKey(name = "fk_requirements_required_checklist_item"))
    @Audited(modifiedColumnName = "required_checklist_item_mod")
    @JsonBackReference
    private ChecklistItens requiredChecklistItem;

}