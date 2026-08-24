package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.annotations.HistorySummaryField;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "bom")
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
@HistorySummaryField(fields = {"bomRevision", "version"}, format = "Bom Revision: %s (%s)")
public class Bom extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id_bom", nullable = true)
    @Audited(modifiedColumnName = "external_id_bom_mod")
    private Long externalIdBom;

    @Column(name = "part_number", nullable = false)
    @Audited(modifiedColumnName = "part_number_mod")
    private String partNumber;

    @Column(name = "board_revision", nullable = true)
    @Audited(modifiedColumnName = "board_revision_mod")
    private String boardRevision;

    @Column(name = "bom_revision", nullable = true)
    @Audited(modifiedColumnName = "bom_revision_mod")
    private String bomRevision;

    @Column(name = "groups")
    @Audited(modifiedColumnName = "groups_mod")
    private String groups;

    @Column(name = "version")
    @Audited(modifiedColumnName = "version_mod")
    private String version;

    @Column(name = "file_extension")
    @Audited(modifiedColumnName = "file_extension_mod")
    private String fileExtension;

    @Column(name = "file_name")
    @Audited(modifiedColumnName = "file_name_mod")
    private String fileName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id", foreignKey = @ForeignKey(name = "fk_bom_file"))
    @Audited(modifiedColumnName = "file_id_mod")
    private File file;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    @Audited(modifiedColumnName = "uploaded_at_mod")
    private LocalDateTime uploadedAt;

    @LastModifiedDate
    @Column(name = "last_modified_at")
    @Audited(modifiedColumnName = "last_modified_at_mod")
    private LocalDateTime lastModifiedAt;


    @Column(name = "create_user", nullable = false, updatable = false)
    @Audited(modifiedColumnName = "create_user_mod")
    private String createUser;

    @Column(name = "last_modified_by")
    @Audited(modifiedColumnName = "last_modified_by_mod")
    private String lastModifiedBy;

    @OneToMany(mappedBy = "bom", orphanRemoval = false)
    @NotAudited
    private List<WorkOrder> workOrders;

    @OneToMany(mappedBy = "bom", orphanRemoval = false)
    @NotAudited
    private List<FeederList> feederLists;
}