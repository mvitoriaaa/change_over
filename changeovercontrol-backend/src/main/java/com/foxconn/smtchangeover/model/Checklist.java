package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.foxconn.smtchangeover.enums.ChecklistAprovStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "checklist")
@EntityListeners(AuditingEntityListener.class)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id")
@ToString(onlyExplicitlyIncluded = true)
public class Checklist extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "template_name")
    @Audited(modifiedColumnName = "template_name_mod")
    private String templateName;

    @Setter(AccessLevel.NONE)
    @Getter(AccessLevel.NONE)
    @Column(name = "is_default_template")
    @Audited(modifiedColumnName = "is_default_template_mod")
    private boolean isDefaultTemplate;

    @Column(name = "total_time")
    @Audited(modifiedColumnName = "total_time_mod")
    private LocalTime totalTime;

    @Column(name = "enable", nullable = false)
    @Audited(modifiedColumnName = "enable_mod")
    private boolean enable;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    @Audited(modifiedColumnName = "status_mod")
    @Setter(AccessLevel.NONE)
    private ChecklistAprovStatus status;

    @Column(name = "observation", length = 150)
    @Audited(modifiedColumnName = "observation_mod")
    private String observation;

    @Column(name = "duplicate", nullable = false)
    @Audited(modifiedColumnName = "duplicate_mod")
    private boolean duplicate;

    @OneToMany(mappedBy = "checklist")
    @NotAudited
    private List<ChecklistItens> checklistItens = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "flow_id")
    @Audited(modifiedColumnName = "flow_id_mod")
    @JsonIgnore
    private Flow flow;

    @Builder
    public Checklist(
            Long id,
            String templateName,
            boolean isDefaultTemplate,
            LocalTime totalTime,
            boolean enable,
            String observation,
            boolean duplicate,
            List<ChecklistItens> checklistItens,
            Flow flow
    ) {
        this.id = id;
        this.templateName = templateName;
        this.isDefaultTemplate = isDefaultTemplate;
        this.totalTime = totalTime;
        this.enable = enable;
        this.observation = observation;
        this.duplicate = duplicate;
        this.checklistItens = checklistItens != null ? checklistItens : new ArrayList<>();
        this.flow = flow;

        this.status = ChecklistAprovStatus.DRAFT;
    }

    protected void syncStatus(ChecklistAprovStatus status) {
        this.status = status;
    }

    public void setIsDefaultTemplate(boolean isDefaultTemplate) {
        this.isDefaultTemplate = isDefaultTemplate;
    }

    public boolean getIsDefaultTemplate() {
        return this.isDefaultTemplate;
    }
}