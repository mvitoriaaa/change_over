package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "resource_items")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited
@EqualsAndHashCode(of = "id", callSuper = false)
public class ResourceItems extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resource_id", nullable = false, foreignKey = @ForeignKey(name = "fk_resource_items_resource"))
    @Audited(modifiedColumnName = "resource_id_mod")
    private Resource resource;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checklist_itens_id", nullable = false, foreignKey = @ForeignKey(name = "fk_resource_items_checklist_itens"))
    @Audited(modifiedColumnName = "checklist_itens_id_mod")
    private ChecklistItens checklistItens;
}