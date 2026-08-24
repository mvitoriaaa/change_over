package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "checklist_comments_itens")
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class ChecklistCommentsItens extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checklist_itens_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_checklist_comments_itens_checklist_itens"))
    @Audited(modifiedColumnName = "checklist_itens_id_mod")
    private ChecklistItens checklistItens;

    @Column(name = "comment", nullable = false, length = 200)
    @Audited(modifiedColumnName = "comment_mod")
    private String comment;

    @Column(name = "created_by_name", nullable = false, updatable = false, length = 100)
    private String createdByName;
}
