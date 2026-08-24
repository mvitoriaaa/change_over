package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.Status;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import org.hibernate.annotations.Synchronize;

import java.time.LocalDateTime;

@Entity
@Immutable
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "view_wf")
@Subselect("SELECT * FROM view_wf")
@Synchronize({"wf", "work_orders", "bom", "feeder_list"})
@EqualsAndHashCode(of = "id", callSuper = false)
public class WfUnifiedView {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "wo_sap_number")
    private String woSapNumber;

    @Column(name = "part_number")
    private String partNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private Status status;

    @Column(name = "smt_line")
    private String smtLine;

    @Column(name = "opened_at")
    private LocalDateTime openedAt;

    @Column(name = "wfExport")
    private LocalDateTime exportAt;

    @Column(name = "wo_import")
    private LocalDateTime woImport;

    @Column(name = "bom_import")
    private LocalDateTime bomImport;

    @Column(name = "feeder_import")
    private LocalDateTime feederImport;

    @Column(name = "created_last_bom")
    private Boolean createdLastBom;

    @Column(name = "created_last_feeder")
    private Boolean createdLastFeeder;

    @Column(name = "priority")
    private Integer priority;

    @Column(name = "version")
    private String version;

    @Column(name = "group_name")
    private String groupName;
}
