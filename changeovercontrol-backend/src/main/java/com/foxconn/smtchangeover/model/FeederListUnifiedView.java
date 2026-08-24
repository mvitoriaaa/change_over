package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.FeederListStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import org.hibernate.annotations.Synchronize;

import java.time.LocalDateTime;

@Entity
@Immutable
@Table(name = "view_feeder_list")
@Subselect("SELECT * FROM view_feeder_list")
@Synchronize({"feeder_list", "bom", "file"})
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "rowId", callSuper = false)
public class FeederListUnifiedView {
    @Id
    @Column(name = "row_id")
    private String rowId;

    @Column(name = "original_id")
    private Long originalId;

    @ManyToOne
    @JoinColumn(
            name = "bom_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false,
            foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT)
    )
    private Bom bom;

    @Column(name = "part_number")
    private String partNumber;

    @Column(name = "pcb_revision")
    private String pcbRevision;

    @Column(name = "feeder_list_revision")
    private String feederListRevision;

    @Column(name = "groups")
    private String group;

    @Column(name = "is_created_by_last_bom")
    private Boolean isCreatedByLastBom;

    @Column(name = "user_upload")
    private String user;

    @Column(name = "version")
    private String version;


    @Column(name = "uploaded_at")
    private LocalDateTime uploadedAt;

    @ManyToOne
    @JoinColumn(
            name = "file_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false,
            foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT)
    )
    private File file;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private FeederListStatus status;

    public FeederList toFeederList() {
        return FeederList.builder()
                .id(this.originalId)
                .bom(this.bom)
                .partNumber(this.partNumber)
                .pcbRevision(this.pcbRevision)
                .feederListRevision(this.feederListRevision)
                .group(this.group)
                .isCreatedByLastBom(this.isCreatedByLastBom)
                .user(this.user)
                .version(this.version)
                .uploadedAt(this.uploadedAt)
                .file(this.file)
                .build();
    }
}