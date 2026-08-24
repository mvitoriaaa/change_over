package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalTime;
import java.util.Set;

@Entity
@Table(name = "checklist_itens")
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
@ToString(exclude = {"checklist", "post", "department"})
public class ChecklistItens extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "id_checklist", foreignKey = @ForeignKey(name = "fk_checklist_itens_checklist"), unique = false)
    @Audited(modifiedColumnName = "id_checklist_mod")
    private Checklist checklist;

    @ManyToOne
    @JoinColumn(name = "id_post", foreignKey = @ForeignKey(name = "fk_post_itens_checklist"), unique = false)
    @Audited(modifiedColumnName = "id_post_mod")
    @JsonBackReference
    private Post post;

    @ManyToOne
    @JoinColumn(name = "id_department", foreignKey = @ForeignKey(name = "fk_department_itens_checklist"), unique = false)
    @Audited(modifiedColumnName = "id_department_mod")
    @JsonBackReference
    private Department department;

    @Column(name = "description")
    @Audited(modifiedColumnName = "description_mod")
    private String description;

    @Column(name = "position")
    @Audited(modifiedColumnName = "position_mod")
    private Long position;

    @Column(name = "activity_time")
    @Audited(modifiedColumnName = "activity_time_mod")
    private LocalTime activityTime;

    @CreatedBy
    @Column(name = "created_by", nullable = false, updatable = false)
    @Audited(modifiedColumnName = "created_by_mod")
    private String createdBy;

    @OneToMany(mappedBy = "blockedChecklistItem", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference
    private Set<Requirements> dependentRequirements;

    @OneToMany(mappedBy = "requiredChecklistItem", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference
    private Set<Requirements> requiredRequirements;

    @OneToMany(mappedBy = "checklistItens", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Set<ResourceItems> resourceItems;

    @OneToMany(mappedBy = "checklistItens", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Set<SubItens> subItens;
}