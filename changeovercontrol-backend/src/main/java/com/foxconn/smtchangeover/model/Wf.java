package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.annotations.HistorySummaryField;
import com.foxconn.smtchangeover.enums.WfStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "wf")
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited
@HistorySummaryField(fields = {"wfRevision", "version"}, format = "Wf Revision: %s (%s)")
@EqualsAndHashCode(of = "id", callSuper = false)
public class Wf extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wo_sap_fk")
    @Audited(modifiedColumnName = "wo_sap_fk_mod")
    private String woSapFk;

    @Column(name = "smt_line", nullable = false)
    @Audited(modifiedColumnName = "smt_line_mod")
    private String smtLine;

    @Column(name = "part_number", nullable = false)
    @Audited(modifiedColumnName = "part_number_mod")
    private String partNumber;

    @Column(name = "user_creation", nullable = false)
    @Audited(modifiedColumnName = "user_creation_mod")
    private String userCreation;

    @Setter(AccessLevel.PRIVATE)
    @Enumerated(EnumType.STRING)
    @Column(name = "wf_status", nullable = false)
    @Audited(modifiedColumnName = "wf_status_mod")
    private WfStatus status;

    @Column(name = "is_created_by_feeder_list")
    @Audited(modifiedColumnName = "is_created_by_feeder_list_mod")
    private Boolean isCreatedByFeederList;

    @Column(name = "version")
    @Audited(modifiedColumnName = "version_mod")
    private String version;

    @Column(name = "opened_at", updatable = false)
    @CreatedDate
    @Audited(modifiedColumnName = "opened_at_mod")
    private LocalDateTime openedAt;

    @Builder
    public Wf(
            Wf wf
    ){
        this.version = wf.getVersion();
        this.openedAt = wf.getOpenedAt();
        this.isCreatedByFeederList = wf.getIsCreatedByFeederList();
        this.woSapFk = wf.getWoSapFk();
        this.smtLine = wf.getSmtLine();
        this.partNumber = wf.getPartNumber();
        this.userCreation = wf.getUserCreation();
        this.id = wf.getId();
        this.status = WfStatus.IN_PROGRESS;
    }

    public void inProgress() {
        this.status = this.status.inProgress(this);
    }

    public void completed() {
        this.status = this.status.completed(this);
    }

    public void cancelled() {
        this.status = this.status.cancelled(this);
    }
}
