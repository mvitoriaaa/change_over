package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.Status;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AccessLevel;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@MappedSuperclass
@Data
@NoArgsConstructor
@SuperBuilder
public abstract class WorkOrderBase extends PersistenceMetadata {

    @Column(name = "external_id_work_order", nullable = true, unique = false)
    @Audited(modifiedColumnName = "external_id_work_order_mod")
    private Long externalIdWorkOrder;

    @Column(name = "work_order_sap_number")
    @Audited(modifiedColumnName = "work_order_sap_number_mod", withModifiedFlag = true)
    private String woSapNumber;

    @Column(name = "work_order_number", nullable = true, unique = false)
    @Audited(modifiedColumnName = "work_order_number_mod")
    private String woNumber;

    @Column(name = "part_number", nullable = false)
    @Audited(modifiedColumnName = "part_number_mod")
    private String partNumber;

    @Column(name = "part_number_description", nullable = false)
    @Audited(modifiedColumnName = "part_number_description_mod")
    private String partNumberDescription;

    @Column(name = "smt_line", nullable = false)
    @Audited(modifiedColumnName = "smt_line_mod")
    private String smtLine;

    @Column(name = "groups", nullable = true)
    @Audited(modifiedColumnName = "groups_mod")
    private String group;

    @Column(name = "priority")
    @Audited(modifiedColumnName = "priority_mod")
    @Max(value = 9)
    @Min(value = 0)
    private Integer priority;

    @Column(name = "quantity", nullable = true)
    @Audited(modifiedColumnName = "quantity_mod")
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_order_status", nullable = false)
    @Audited(modifiedColumnName = "work_order_status_mod")
    private Status status;

    @Column(name = "user_creation", nullable = true)
    @Audited(modifiedColumnName = "user_creation_mod")
    private String userCreation;
}