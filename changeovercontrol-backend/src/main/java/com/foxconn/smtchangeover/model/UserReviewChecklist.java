package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.enums.UserReviewChecklistStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "user_review_checklist")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class UserReviewChecklist extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checklist_id", foreignKey = @ForeignKey(name = "fk_checklist_approval_checklist"))
    @Audited(modifiedColumnName = "checklist_id_mod")
    private Checklist checklist;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "flow_id", foreignKey = @ForeignKey(name = "fk_flow_approval_checklist"))
    @Audited(modifiedColumnName = "flow_id_mod")
    private Flow flow;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "fk_user_checklist_approval"))
    @Audited(modifiedColumnName = "user_id_mod")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    @Audited(modifiedColumnName = "status_mod")
    @Setter(AccessLevel.NONE)
    private UserReviewChecklistStatus status = UserReviewChecklistStatus.PENDING;

    @Column(name = "observation")
    @Audited(modifiedColumnName = "observations_mod")
    private String observation;

    @Enumerated(EnumType.STRING)
    @Column(name = "responsibilty")
    @Audited(modifiedColumnName = "responsibilty_mod")
    private UserResponsibility responsibilty;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "temporary_registration_id", foreignKey = @ForeignKey(name = "fk_user_review_checklist_temp_registration"))
    @Audited(modifiedColumnName = "temporary_registration_id_mod")
    private TemporaryRegistration temporaryRegistration;

    @Builder
    public UserReviewChecklist(
            Checklist checklist,
            Flow flow,
            User user,
            String observation,
            TemporaryRegistration temporaryRegistration,
            UserResponsibility responsibilty
    ) {
        this.checklist = checklist;
        this.flow = flow;
        this.user = user;
        this.status = UserReviewChecklistStatus.PENDING;
        this.observation = observation;
        this.responsibilty = responsibilty;
        this.temporaryRegistration = temporaryRegistration;

    }

    protected void syncStatus(UserReviewChecklistStatus nextStatus) {
        this.status = nextStatus;
    }

    public void setTemporaryRegistration(TemporaryRegistration temporaryRegistration) {
        this.temporaryRegistration = temporaryRegistration;
    }

}