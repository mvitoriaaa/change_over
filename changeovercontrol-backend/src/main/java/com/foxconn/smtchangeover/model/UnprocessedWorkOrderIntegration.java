package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.Status;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.lang.reflect.Field;

@Entity
@Table(name = "unprocessed_work_order_integration")
@AttributeOverrides({
        @AttributeOverride(
                name = "woNumber",
                column = @Column(name = "work_order_number", nullable = false, unique = false)
        )
})
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class UnprocessedWorkOrderIntegration extends WorkOrderBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "original_work_order_id",
            foreignKey = @ForeignKey(name = "fk_unprocessed_work_order_integration_work_order"),
            nullable = false
    )
    private WorkOrder originalWorkOrder;

    @Column(name = "failure_reason")
    private String failureReason;


    /**
     * Construtor que clona os atributos dinamicamente da classe WorkOrder.
     *
     * @param workOrder Instância de WorkOrder para clonar os valores.
     */
    public UnprocessedWorkOrderIntegration(WorkOrder workOrder) {
        super();
        if (workOrder != null) {
            for (Field field : WorkOrderBase.class.getDeclaredFields()) {
                field.setAccessible(true);
                try {
                    field.set(this, field.get(workOrder));
                } catch (IllegalAccessException e) {
                    throw new RuntimeException("Erro ao clonar atributos de WorkOrder: " + e.getMessage(), e);
                }
            }
            this.setOriginalWorkOrder(workOrder);
        }
    }

    @Override
    protected void doOnPrePersist() {
        if (this.getStatus() == null) {
            this.setStatus(Status.NO_STARTED);
        }
        if (this.getPriority() == null) {
            this.setPriority(0);
        }
    }
}