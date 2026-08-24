package com.foxconn.smtchangeover.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import org.hibernate.annotations.Synchronize;

import java.time.LocalDateTime;

@Entity
@Immutable
@Table(name = "view_work_order_location")
@Subselect("SELECT * FROM view_work_order_location")
@Synchronize({"work_orders", "bom", "feeder_list", "wf", "tr_item", "assembly"})
@Data
@EqualsAndHashCode(of = "workOrderId", callSuper = false)
public class WorkOrderLocation {
    @Id // O ID da View é o mesmo da Work Order
    @Column(name = "work_order_id")
    private Long workOrderId;

    @Column(name = "work_order_number")
    private String workOrderNumber;

    @Column(name = "work_order_sap_number")
    private String workOrderSapNumber;

    @Column(name = "part_number")
    private String partNumber;

    @Column(name = "work_order_status")
    private String workOrderStatus;

    @Column(name = "opened_at")
    private LocalDateTime openedAt;

    @Column(name = "has_bom")
    private boolean hasBom;

    @Column(name = "bom_id")
    private Long bomId;

    @Column(name = "has_feeder")
    private boolean hasFeeder;

    @Column(name = "feeder_list_id")
    private Long feederListId;

    @Column(name = "has_wf")
    private boolean hasWf;

    @Column(name = "wf_id")
    private Long wfId;

    @Column(name = "has_tr")
    private boolean hasTr;

    @Column(name = "tr_id")
    private Long trId;

    @Column(name = "has_assembly")
    private boolean hasAssembly;

    @Column(name = "assembly_id")
    private Long assemblyId;

    // Seus campos calculados no SQL
    @Column(name = "current_location")
    private String currentLocation;

    @Column(name = "detailed_status")
    private String detailedStatus;
}