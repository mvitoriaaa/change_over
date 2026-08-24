package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.annotations.HistorySummaryField;
import com.foxconn.smtchangeover.enums.FeederListStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "feeder_list")
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
@ToString(exclude = {"bom", "workOrders", "file"})
@HistorySummaryField(fields = {"feederListRevision", "version"}, format = "Feeder List Revision: %s (%s)")
public class FeederList extends PersistenceMetadata{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "bom_id", foreignKey = @ForeignKey(name = "fk_bom_feeder_list"))
    @Audited(modifiedColumnName = "bom_id_mod")
    private Bom bom;

    @OneToMany(mappedBy = "feederList")
    @NotAudited
    private List<WorkOrder> workOrders;

    @Column(name = "part_number")
    @Audited(modifiedColumnName = "part_number_mod")
    private String partNumber;

    @Column(name = "pcb_revision")
    @Audited(modifiedColumnName = "pcb_revision_mod")
    private String pcbRevision;

    @Column(name = "feeder_list_revision")
    @Audited(modifiedColumnName = "feeder_list_revision_mod")
    private String feederListRevision;

    @Column(name = "groups")
    @Audited(modifiedColumnName = "groups_mod")
    private String group;

    @Column(name = "is_created_by_last_bom")
    @Audited(modifiedColumnName = "is_created_by_last_bom_mod")
    private Boolean isCreatedByLastBom;

    @Column(name = "user_upload")
    @Audited(modifiedColumnName = "user_upload_mod")
    private String user;

    @Column(name = "version")
    @Audited(modifiedColumnName = "version_mod")
    private String version;

    @Column(name = "uploaded_at", updatable = false)
    @CreatedDate
    @Audited(modifiedColumnName = "uploaded_at_mod")
    private LocalDateTime uploadedAt;

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(
            name = "file_id",
            referencedColumnName = "id",
            foreignKey = @ForeignKey(name = "fk_file_feeder_list_")
    )
    @Audited(modifiedColumnName = "file_id_mod")
    private File file;

    @Setter(AccessLevel.PRIVATE)
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    @Audited(modifiedColumnName = "status_mod")
    private FeederListStatus status;


    @Builder
    public FeederList(
            Long id,
            Bom bom,
            List<WorkOrder> workOrders,
            String partNumber,
            String pcbRevision,
            String feederListRevision,
            String group,
            Boolean isCreatedByLastBom,
            String user,
            String version,
            LocalDateTime uploadedAt,
            File file
    ) {
        this.id = id;
        this.bom = bom;
        this.workOrders = workOrders;
        this.partNumber = partNumber;
        this.pcbRevision = pcbRevision;
        this.feederListRevision = feederListRevision;
        this.group = group;
        this.isCreatedByLastBom = isCreatedByLastBom;
        this.user = user;
        this.version = version;
        this.uploadedAt = uploadedAt;
        this.file = file;
        this.status = FeederListStatus.COMPLETED;
    }

    public void inProgress() {
        this.status = this.status.inProgress(this);
    }

    public void completed() {
        this.status = this.status.inProgress(this);
    }
}