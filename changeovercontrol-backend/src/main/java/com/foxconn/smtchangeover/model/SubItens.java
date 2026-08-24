package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "sub_items")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited
@EqualsAndHashCode(of = "id", callSuper = false)
public class SubItens extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checklist_itens_id", nullable = false, foreignKey = @ForeignKey(name = "fk_resource_items_checklist_itens"))
    @Audited(modifiedColumnName = "checklist_itens_id_mod")
    private ChecklistItens checklistItens;
}